package com.salman.distancemeter.ar;

import android.app.Activity;
import android.content.Context;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.Surface;
import android.view.WindowManager;

import com.google.ar.core.Anchor;
import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Camera;
import com.google.ar.core.Config;
import com.google.ar.core.Coordinates2d;
import com.google.ar.core.DepthPoint;
import com.google.ar.core.Frame;
import com.google.ar.core.HitResult;
import com.google.ar.core.Plane;
import com.google.ar.core.Session;
import com.google.ar.core.Trackable;
import com.google.ar.core.TrackingState;
import com.salman.distancemeter.ui.ArOverlayView;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Minimal ARCore session: camera background, centre hit test, two anchors and their screen projection.
 */
public final class ArMeasureController implements GLSurfaceView.Renderer {

    public interface Listener {
        void onStatus(boolean tracking, int pointCount, double distanceMeters);

        void onPlaceFailed();

        void onError();
    }

    private static final String VERTEX_SHADER =
            "attribute vec4 a_Position;\n"
                    + "attribute vec2 a_TexCoord;\n"
                    + "varying vec2 v_TexCoord;\n"
                    + "void main() {\n"
                    + "  gl_Position = a_Position;\n"
                    + "  v_TexCoord = a_TexCoord;\n"
                    + "}\n";

    private static final String FRAGMENT_SHADER =
            "#extension GL_OES_EGL_image_external : require\n"
                    + "precision mediump float;\n"
                    + "varying vec2 v_TexCoord;\n"
                    + "uniform samplerExternalOES sTexture;\n"
                    + "void main() {\n"
                    + "  gl_FragColor = texture2D(sTexture, v_TexCoord);\n"
                    + "}\n";

    private static final float[] QUAD = {-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f};

    private final WindowManager windowManager;
    private final FloatBuffer quadBuffer;
    private final FloatBuffer texBuffer;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] viewProjection = new float[16];
    private final float[] world = new float[4];
    private final float[] clip = new float[4];
    private final List<Anchor> anchors = new ArrayList<>();

    private GLSurfaceView surface;
    private ArOverlayView overlay;
    private Listener listener;
    private Session session;
    private boolean installRequested;
    private boolean installPendingNow;
    private int textureId;
    private int program;
    private int positionAttr;
    private int texCoordAttr;
    private int viewWidth;
    private int viewHeight;
    private boolean geometryChanged = true;
    private boolean texReady;

    private volatile boolean addRequested;
    private volatile boolean undoRequested;
    private volatile boolean clearRequested;

    private boolean lastTracking;
    private int lastCount = -1;
    private double lastDistance = Double.NaN;

    public ArMeasureController(Context context) {
        windowManager = (WindowManager) context.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
        quadBuffer = ByteBuffer.allocateDirect(QUAD.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        quadBuffer.put(QUAD);
        quadBuffer.position(0);
        texBuffer = ByteBuffer.allocateDirect(QUAD.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    public void attach(GLSurfaceView glSurface, ArOverlayView overlayView, Listener l) {
        surface = glSurface;
        overlay = overlayView;
        listener = l;
        surface.setPreserveEGLContextOnPause(true);
        surface.setEGLContextClientVersion(2);
        surface.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        surface.setRenderer(this);
        surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        surface.setWillNotDraw(false);
    }

    /**
     * Returns false when ARCore could not be started (not installed, declined, incompatible, camera busy).
     */
    public boolean isInstallPending() {
        return installPendingNow;
    }

    public boolean resume(Activity activity) {
        installPendingNow = false;
        try {
            if (session == null) {
                ArCoreApk.InstallStatus status = ArCoreApk.getInstance().requestInstall(activity, !installRequested);
                if (status == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    installRequested = true;
                    installPendingNow = true;
                    return false;
                }
                session = new Session(activity);
                Config config = new Config(session);
                config.setUpdateMode(Config.UpdateMode.LATEST_CAMERA_IMAGE);
                config.setFocusMode(Config.FocusMode.AUTO);
                config.setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL);
                if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                    config.setDepthMode(Config.DepthMode.AUTOMATIC);
                }
                session.configure(config);
            }
            session.resume();
            geometryChanged = true;
            surface.onResume();
            return true;
        } catch (Exception e) {
            session = null;
            return false;
        }
    }

    public void pause() {
        if (surface != null) {
            surface.onPause();
        }
        if (session != null) {
            try {
                session.pause();
            } catch (RuntimeException e) {
                // session already paused
            }
        }
    }

    public void release() {
        if (session != null) {
            session.close();
            session = null;
        }
    }

    public void requestAdd() {
        addRequested = true;
    }

    public void requestUndo() {
        undoRequested = true;
    }

    public void requestClear() {
        clearRequested = true;
    }

    // ---- GL renderer ----

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        int[] tex = new int[1];
        GLES20.glGenTextures(1, tex, 0);
        textureId = tex[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);

        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs);
        GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        positionAttr = GLES20.glGetAttribLocation(program, "a_Position");
        texCoordAttr = GLES20.glGetAttribLocation(program, "a_TexCoord");
    }

    private static int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        return shader;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        viewWidth = width;
        viewHeight = height;
        GLES20.glViewport(0, 0, width, height);
        geometryChanged = true;
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        Session s = session;
        if (s == null || viewWidth == 0 || viewHeight == 0) {
            return;
        }
        try {
            if (geometryChanged) {
                int rotation = windowManager != null ? windowManager.getDefaultDisplay().getRotation() : Surface.ROTATION_0;
                s.setDisplayGeometry(rotation, viewWidth, viewHeight);
                geometryChanged = false;
            }
            s.setCameraTextureName(textureId);
            Frame frame = s.update();
            drawBackground(frame);

            Camera camera = frame.getCamera();
            boolean tracking = camera.getTrackingState() == TrackingState.TRACKING;

            if (clearRequested) {
                clearRequested = false;
                detachAll();
            }
            if (undoRequested) {
                undoRequested = false;
                if (!anchors.isEmpty()) {
                    anchors.remove(anchors.size() - 1).detach();
                }
            }
            if (addRequested) {
                addRequested = false;
                if (tracking) {
                    placePoint(frame);
                } else if (listener != null) {
                    listener.onPlaceFailed();
                }
            }

            project(camera);
            reportStatus(tracking);
        } catch (Exception e) {
            if (listener != null) {
                listener.onError();
            }
        }
    }

    private void drawBackground(Frame frame) {
        if (frame.hasDisplayGeometryChanged() || !texReady) {
            texReady = true;
            texBuffer.clear();
            frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, quadBuffer,
                    Coordinates2d.TEXTURE_NORMALIZED, texBuffer);
        }
        quadBuffer.position(0);
        texBuffer.position(0);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);
        GLES20.glUseProgram(program);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId);
        GLES20.glVertexAttribPointer(positionAttr, 2, GLES20.GL_FLOAT, false, 0, quadBuffer);
        GLES20.glVertexAttribPointer(texCoordAttr, 2, GLES20.GL_FLOAT, false, 0, texBuffer);
        GLES20.glEnableVertexAttribArray(positionAttr);
        GLES20.glEnableVertexAttribArray(texCoordAttr);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisableVertexAttribArray(positionAttr);
        GLES20.glDisableVertexAttribArray(texCoordAttr);
        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
    }

    private void placePoint(Frame frame) {
        List<HitResult> hits = frame.hitTest(viewWidth / 2f, viewHeight / 2f);
        for (HitResult hit : hits) {
            Trackable t = hit.getTrackable();
            boolean usable = (t instanceof Plane && ((Plane) t).isPoseInPolygon(hit.getHitPose()))
                    || t instanceof DepthPoint
                    || (t instanceof com.google.ar.core.Point
                    && ((com.google.ar.core.Point) t).getOrientationMode()
                    == com.google.ar.core.Point.OrientationMode.ESTIMATED_SURFACE_NORMAL);
            if (usable) {
                if (anchors.size() >= 2) {
                    detachAll();
                }
                anchors.add(hit.createAnchor());
                return;
            }
        }
        if (listener != null) {
            listener.onPlaceFailed();
        }
    }

    private void detachAll() {
        for (Anchor a : anchors) {
            a.detach();
        }
        anchors.clear();
    }

    private void project(Camera camera) {
        camera.getProjectionMatrix(projection, 0, 0.05f, 100f);
        camera.getViewMatrix(view, 0);
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);
        float[] xy = new float[4];
        boolean[] valid = new boolean[2];
        int count = anchors.size();
        for (int i = 0; i < count && i < 2; i++) {
            Anchor a = anchors.get(i);
            if (a.getTrackingState() != TrackingState.TRACKING) {
                continue;
            }
            world[0] = a.getPose().tx();
            world[1] = a.getPose().ty();
            world[2] = a.getPose().tz();
            world[3] = 1f;
            Matrix.multiplyMV(clip, 0, viewProjection, 0, world, 0);
            if (clip[3] > 0.0001f) {
                float nx = clip[0] / clip[3];
                float ny = clip[1] / clip[3];
                xy[i * 2] = (nx * 0.5f + 0.5f) * viewWidth;
                xy[i * 2 + 1] = (1f - (ny * 0.5f + 0.5f)) * viewHeight;
                valid[i] = true;
            }
        }
        if (overlay != null) {
            overlay.updateProjection(xy, valid, Math.min(count, 2));
        }
    }

    private void reportStatus(boolean tracking) {
        int count = anchors.size();
        double distance = Double.NaN;
        if (count >= 2) {
            float dx = anchors.get(0).getPose().tx() - anchors.get(1).getPose().tx();
            float dy = anchors.get(0).getPose().ty() - anchors.get(1).getPose().ty();
            float dz = anchors.get(0).getPose().tz() - anchors.get(1).getPose().tz();
            distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        boolean changed = tracking != lastTracking || count != lastCount
                || Double.isNaN(distance) != Double.isNaN(lastDistance)
                || (!Double.isNaN(distance) && Math.abs(distance - lastDistance) > 0.002);
        if (changed) {
            lastTracking = tracking;
            lastCount = count;
            lastDistance = distance;
            if (listener != null) {
                listener.onStatus(tracking, count, distance);
            }
        }
    }
}

package com.cognition.tiltball;

import android.content.Context;
import android.opengl.GLSurfaceView;

/**
 * GL surface configured for OpenGL ES 2.0. Holds the renderer and the sensor
 * bridge so they can share a single {@link World} instance.
 */
public class GameView extends GLSurfaceView {

    private final World world;
    private final GameRenderer renderer;
    private final SensorBridge sensors;

    public GameView(Context ctx) {
        super(ctx);
        this.world = new World();
        this.renderer = new GameRenderer(world);
        this.sensors = new SensorBridge(ctx, world);

        setEGLContextClientVersion(2);
        setRenderer(renderer);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
    }

    @Override
    public void onResume() {
        super.onResume();
        sensors.start();
    }

    @Override
    public void onPause() {
        super.onPause();
        sensors.stop();
    }
}

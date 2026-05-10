package com.cognition.tiltball;

/**
 * Game-state container. Owns one {@link Ball} and one {@link Floor}, and
 * applies tilt-driven acceleration plus simple AABB walls each step.
 *
 * <p>Units: 1.0 = 1 metre. Gravity is applied indirectly through the floor's
 * tilt — the ball never leaves the floor in this starter. Implementing
 * altitude / falling off is left as an exercise.
 */
public class World {

    /** Half-extent of the playing area along X. */
    public static final float HALF_X = 4.0f;
    /** Half-extent of the playing area along Z. */
    public static final float HALF_Z = 4.0f;

    private final Ball ball = new Ball();
    private final Floor floor = new Floor();

    /** Tilt around the Z axis (positive = right side down). */
    private volatile float tiltX;
    /** Tilt around the X axis (positive = far side down). */
    private volatile float tiltZ;

    public Ball ball() { return ball; }
    public Floor floor() { return floor; }
    public float tiltX() { return tiltX; }
    public float tiltZ() { return tiltZ; }

    public void setTilt(float x, float z) {
        // Clamp to keep the floor from looking like a roller coaster.
        this.tiltX = clamp(x, -0.6f, 0.6f);
        this.tiltZ = clamp(z, -0.6f, 0.6f);
    }

    /** Step physics by {@code dt} seconds. */
    public void step(float dt) {
        // Gravity component along the tilted floor surface. With small angles,
        // sin(theta) ~= theta, so we approximate directly with the tilt value.
        final float g = 9.81f;
        ball.vx += g * tiltX * dt;
        ball.vz += g * tiltZ * dt;

        // Crude rolling friction.
        final float friction = (float) Math.pow(0.985, dt * 60.0);
        ball.vx *= friction;
        ball.vz *= friction;

        ball.x += ball.vx * dt;
        ball.z += ball.vz * dt;

        // Bounce off the floor edges.
        if (ball.x < -HALF_X + ball.radius) { ball.x = -HALF_X + ball.radius; ball.vx = -ball.vx * 0.4f; }
        if (ball.x >  HALF_X - ball.radius) { ball.x =  HALF_X - ball.radius; ball.vx = -ball.vx * 0.4f; }
        if (ball.z < -HALF_Z + ball.radius) { ball.z = -HALF_Z + ball.radius; ball.vz = -ball.vz * 0.4f; }
        if (ball.z >  HALF_Z - ball.radius) { ball.z =  HALF_Z - ball.radius; ball.vz = -ball.vz * 0.4f; }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}

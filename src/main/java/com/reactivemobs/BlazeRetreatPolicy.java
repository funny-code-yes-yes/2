package com.reactivemobs;

final class BlazeRetreatPolicy {
    static final double MAX_HORIZONTAL_SPEED = 0.12;
    static final double CLOSE_ACCELERATION = 0.014;
    static final double MEDIUM_ACCELERATION = 0.0105;
    static final double FAR_ACCELERATION = 0.007;
    static final double MAX_ASCENT_SPEED = 0.11;
    static final double MAX_DESCENT_SPEED = 0.09;
    static final double ASCENT_ACCELERATION = 0.011;
    static final double DESCENT_ACCELERATION = 0.009;
    static final double END_RETREAT_DAMPING = 0.35;

    private BlazeRetreatPolicy() {}

    static double acceleration(double distance) {
        return distance < 5.5 ? CLOSE_ACCELERATION
                : distance < 7.0 ? MEDIUM_ACCELERATION : FAR_ACCELERATION;
    }

    static double capHorizontalSpeed(double speed) {
        return Math.min(speed, MAX_HORIZONTAL_SPEED);
    }

    static double dampEndedRetreatVelocity(double velocity) {
        return velocity * END_RETREAT_DAMPING;
    }

    static double ascentVelocity(double velocity) {
        return Math.min(MAX_ASCENT_SPEED, velocity + ASCENT_ACCELERATION);
    }

    static double descentVelocity(double velocity) {
        return Math.max(-MAX_DESCENT_SPEED, velocity - DESCENT_ACCELERATION);
    }

    static boolean shouldEndRetreat(double distance) {
        return distance >= 9.0;
    }
}

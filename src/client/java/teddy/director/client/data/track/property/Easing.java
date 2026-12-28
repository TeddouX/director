package teddy.director.client.data.track.property;

import org.jspecify.annotations.Nullable;

public enum Easing {
    LINEAR("Linear",                            (t, _) -> t,                                            false),

    // SINE
    EASE_IN_SINE("Ease In Sine",                (t, _) -> 1 - Math.cos(t * Math.PI / 2),                false),
    EASE_OUT_SINE("Ease Out Sine",              (t, _) -> Math.sin(t * Math.PI / 2),                    false),
    EASE_IN_OUT_SINE("Ease In Out Sine",        (t, _) -> -(Math.cos(Math.PI * t) - 1) / 2,             false),

    // QUADRATIC
    EASE_IN_QUAD("Ease In Quadratic",           (t, _) -> easeIn(Easing::power, t, 2),                  false),
    EASE_OUT_QUAD("Ease Out Quadratic",         (t, _) -> easeOut(Easing::power, t, 2),                 false),
    EASE_IN_OUT_QUAD("Ease In Out Quadratic",   (t, _) -> easeInOut(Easing::power, t, 2),               false),

    // CUBIC
    EASE_IN_CUBIC("Ease In Cubic",              (t, _) -> easeIn(Easing::power, t, 3),                  false),
    EASE_OUT_CUBIC("Ease Out Cubic",            (t, _) -> easeOut(Easing::power, t, 3),                 false),
    EASE_IN_OUT_CUBIC("Ease In Out Cubic",      (t, _) -> easeInOut(Easing::power, t, 3),               false),

    // POWER
    EASE_IN_POW("Ease In Pow",                  (t, k) -> easeIn(Easing::power, t, k),                  true),
    EASE_OUT_POW("Ease Out Pow",                (t, k) -> easeOut(Easing::power, t, k),                 true),
    EASE_IN_OUT_POW("Ease In Out Pow",          (t, k) -> easeInOut(Easing::power, t, k),               true),

    // EXPONENTIAL
    EASE_IN_EXPO("Ease In Exponential",         (t, k) -> easeIn(Easing::expo, t, k),                   true),
    EASE_OUT_EXPO("Ease Out Exponential",       (t, k) -> easeOut(Easing::expo, t, k),                  true),
    EASE_IN_OUT_EXPO("Ease In Out Exponential", (t, k) -> easeInOut(Easing::expo, t, k),                true),

    // CIRCULAR
    EASE_IN_CIRC("Ease In Circular",            (t, _) -> 1 - Math.sqrt(1 - t * t),                     false),
    EASE_OUT_CIRC("Ease Out Circular",          (t, _) -> Math.sqrt(1 - Math.pow(t - 1, 2)),            false),
    EASE_IN_OUT_CIRC("Ease In Out Circular",    (t, _) ->
            t < 0.5
                ? (1 - Math.sqrt(1 - Math.pow(2 * t, 2))) / 2
                : (Math.sqrt(1 - Math.pow(-2 * t + 2, 2)) + 1) / 2,
            false
    ),

    // BACK
    EASE_IN_BACK("Ease In Back",                (t, k) -> easeIn(Easing::back, t, k),                   true),
    EASE_OUT_BACK("Ease Out Back",              (t, k) -> easeOut(Easing::back, t, k),                  true),
    EASE_IN_OUT_BACK("Ease In Out Back",        (t, k) -> easeInOut(Easing::back, t, k * 1.525),        true),

    // ELASTIC
    EASE_IN_ELASTIC("Ease In Elastic",          (t, k1, k2) -> easeIn(Easing::elastic, t, k1, k2),      true),
    EASE_OUT_ELASTIC("Ease Out Elastic",        (t, k1, k2) -> easeOut(Easing::elastic, t, k1, k2),     true),
    EASE_IN_OUT_ELASTIC("Ease In Out Elastic",  (t, k1, k2) -> easeInOut(Easing::elastic, t, k1, k2),   true),

    // BOUNCE
    EASE_IN_BOUNCE("Ease In Bounce",            (t, _) -> easeIn(Easing::bounce, t, -1),                false),
    EASE_OUT_BOUNCE("Ease Out Bounce",          (t, _) -> easeOut(Easing::bounce, t, -1),               false),
    EASE_IN_OUT_BOUNCE("Ease In Out Bounce",    (t, _) -> easeInOut(Easing::bounce, t, -1),             false);

    public static final double POW_EXPONENT_DEFAULT = 4;
    public static final double EXPO_STEEPNESS_DEFAULT = 10;
    public static final double BACK_OVERSHOOT_DEFAULT = 1.70158;
    public static final double ELASTIC_AMPLITUDE_DEFAULT = 1.70158;
    public static final double ELASTIC_PERIOD_DEFAULT = 0.3;
    public static final double ELASTIC_PERIOD_INOUT_DEFAULT = 0.5;

    public static final Easing DEFAULT = Easing.LINEAR;

    final String name;
    final @Nullable EasingFunc2 func2;
    final @Nullable EasingFunc3 func3;
    final boolean parameterized2;
    final boolean parameterized3;

    Easing(String name, @Nullable EasingFunc2 func, boolean parameterized) {
        this.name = name;
        this.func2 = func;
        this.func3 = null;
        this.parameterized2 = parameterized;
        this.parameterized3 = false;
    }

    Easing(String name, @Nullable EasingFunc3 func, boolean parameterized) {
        this.name = name;
        this.func2 = null;
        this.func3 = func;
        this.parameterized2 = false;
        this.parameterized3 = parameterized;
    }

    public String getName() {
        return name;
    }

    public @Nullable EasingFunc2 getFunc2() {
        return func2;
    }

    public @Nullable EasingFunc3 getFunc3() {
        return func3;
    }

    public boolean isParameterized2() {
        return parameterized2;
    }

    public boolean isParameterized3() {
        return parameterized3;
    }

    static double power(double t, double n) {
        return Math.pow(t, n);
    }

    static double expo(double t, double k) {
        if (t <= 0 || t >= 1) return t;
        return Math.pow(2, k * (t - 1));
    }

    static double back(double t, double s) {
        return t * t * ((s + 1) * t - s);
    }

    static double elastic(double t, double a, double p) {
        if (t <= 0 || t >= 1) return t;

        double shift = p / (2 * Math.PI) * Math.asin(1 / a);
        return -a * Math.pow(2, 10 * (t - 1))
                * Math.sin((t - 1 - shift) * 2 * Math.PI / p);
    }

    private static double bounceOut(double t) {
        final double n = 7.5625;
        final double d = 2.75;

        if (t < 1 / d) {
            return n * t * t;
        } else if (t < 2 / d) {
            t -= 1.5 / d;
            return n * t * t + 0.75;
        } else if (t < 2.5 / d) {
            t -= 2.25 / d;
            return n * t * t + 0.9375;
        } else {
            t -= 2.625 / d;
            return n * t * t + 0.984375;
        }
    }

    static double bounce(double t, double unused) {
        return 1 - bounceOut(1 - t);
    }

    static double easeIn(EasingFunc2 f, double t, double k) {
        return f.apply(t, k);
    }

    static double easeOut(EasingFunc2 f, double t, double k) {
        return 1 - f.apply(1 - t, k);
    }

    static double easeInOut(EasingFunc2 f, double t, double k) {
        return t < 0.5 ? f.apply(2 * t, k) / 2 : 1 - f.apply(2 - 2 * t, k) / 2;
    }

    static double easeIn(EasingFunc3 f, double t, double k1, double k2) {
        return f.apply(t, k1, k2);
    }

    static double easeOut(EasingFunc3 f, double t, double k1, double k2) {
        return 1 - f.apply(1 - t, k1, k2);
    }

    static double easeInOut(EasingFunc3 f, double t, double k1, double k2) {
        return t < 0.5 ? f.apply(2 * t, k1, k2) / 2 : 1 - f.apply(2 - 2 * t, k1, k2) / 2;
    }

    @FunctionalInterface
    public interface EasingFunc2 {
        double apply(double t, double p1);
    }

    @FunctionalInterface
    public interface EasingFunc3 {
        double apply(double t, double p1, double p2);
    }
}

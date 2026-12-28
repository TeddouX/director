package teddy.director.client.data;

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
    EASE_IN_OUT_BACK("Ease In Out Back",        (t, k) -> easeInOut(Easing::back, t, k * 1.525f),        true),

    // ELASTIC
    EASE_IN_ELASTIC("Ease In Elastic",          (t, k1, k2) -> easeIn(Easing::elastic, t, k1, k2),      true),
    EASE_OUT_ELASTIC("Ease Out Elastic",        (t, k1, k2) -> easeOut(Easing::elastic, t, k1, k2),     true),
    EASE_IN_OUT_ELASTIC("Ease In Out Elastic",  (t, k1, k2) -> easeInOut(Easing::elastic, t, k1, k2),   true),

    // BOUNCE
    EASE_IN_BOUNCE("Ease In Bounce",            (t, _) -> easeIn(Easing::bounce, t, -1),                false),
    EASE_OUT_BOUNCE("Ease Out Bounce",          (t, _) -> easeOut(Easing::bounce, t, -1),               false),
    EASE_IN_OUT_BOUNCE("Ease In Out Bounce",    (t, _) -> easeInOut(Easing::bounce, t, -1),             false);

    public static final float POW_EXPONENT_DEFAULT = 4;
    public static final float EXPO_STEEPNESS_DEFAULT = 10;
    public static final float BACK_OVERSHOOT_DEFAULT = 1.70158f;
    public static final float ELASTIC_AMPLITUDE_DEFAULT = 1.70158f;
    public static final float ELASTIC_PERIOD_DEFAULT = 0.3f;
    public static final float ELASTIC_PERIOD_INOUT_DEFAULT = 0.5f;

    public static final Easing DEFAULT = Easing.LINEAR;

    final String name;
    final Easing.@Nullable EasingFunc1 func1;
    final Easing.@Nullable EasingFunc2 func2;
    final boolean parameterized1;
    final boolean parameterized2;

    Easing(String name, Easing.@Nullable EasingFunc1 func, boolean parameterized) {
        this.name = name;
        this.func1 = func;
        this.func2 = null;
        this.parameterized1 = parameterized;
        this.parameterized2 = false;
    }

    Easing(String name, Easing.@Nullable EasingFunc2 func, boolean parameterized) {
        this.name = name;
        this.func1 = null;
        this.func2 = func;
        this.parameterized1 = false;
        this.parameterized2 = parameterized;
    }

    public double apply(double t, float param1, float param2, double a, double b) {
        double eased = 0;
        if (getFunc1() != null)
            eased = getFunc1().apply(t, param1);
        else if (getFunc2() != null)
            eased = getFunc2().apply(t, param1, param2);

        return a + (b - a) * eased;
    }

    public static float getDefaultParam1Value(Easing easing) {
        return switch (easing) {
            case EASE_IN_POW, EASE_OUT_POW, EASE_IN_OUT_POW -> POW_EXPONENT_DEFAULT;
            case EASE_IN_EXPO, EASE_OUT_EXPO, EASE_IN_OUT_EXPO -> EXPO_STEEPNESS_DEFAULT;
            case EASE_IN_BACK, EASE_OUT_BACK, EASE_IN_OUT_BACK -> BACK_OVERSHOOT_DEFAULT;
            case EASE_IN_ELASTIC, EASE_OUT_ELASTIC, EASE_IN_OUT_ELASTIC -> ELASTIC_AMPLITUDE_DEFAULT;

            default -> 0f;
        };
    }

    public static float getDefaultParam2Value(Easing easing) {
        return switch (easing) {
            case EASE_IN_ELASTIC, EASE_OUT_ELASTIC -> ELASTIC_PERIOD_DEFAULT;
            case EASE_IN_OUT_ELASTIC -> ELASTIC_PERIOD_INOUT_DEFAULT;

            default -> 0f;
        };
    }

    public static String getParam1Name(Easing easing) {
        return switch (easing) {
            case EASE_IN_POW, EASE_OUT_POW, EASE_IN_OUT_POW -> "Exponent";
            case EASE_IN_EXPO, EASE_OUT_EXPO, EASE_IN_OUT_EXPO -> "Steepness";
            case EASE_IN_BACK, EASE_OUT_BACK, EASE_IN_OUT_BACK -> "Overshoot";
            case EASE_IN_ELASTIC, EASE_OUT_ELASTIC, EASE_IN_OUT_ELASTIC -> "Amplitude";

            default -> "";
        };
    }

    public static String getParam2Name(Easing easing) {
        return switch (easing) {
            case EASE_IN_ELASTIC, EASE_OUT_ELASTIC, EASE_IN_OUT_ELASTIC -> "Period";

            default -> "";
        };
    }

    public String getName() {
        return name;
    }

    public Easing.@Nullable EasingFunc1 getFunc1() {
        return func1;
    }

    public Easing.@Nullable EasingFunc2 getFunc2() {
        return func2;
    }

    public boolean isParameterized1() {
        return parameterized1;
    }

    public boolean isParameterized2() {
        return parameterized2;
    }

    public boolean isParameterized() {
        return isParameterized1() || isParameterized2();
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

    static double easeIn(EasingFunc1 f, double t, float k) {
        return f.apply(t, k);
    }

    static double easeOut(EasingFunc1 f, double t, float k) {
        return 1 - f.apply(1 - t, k);
    }

    static double easeInOut(EasingFunc1 f, double t, float k) {
        return t < 0.5 ? f.apply(2 * t, k) / 2 : 1 - f.apply(2 - 2 * t, k) / 2;
    }

    static double easeIn(EasingFunc2 f, double t, float k1, float k2) {
        return f.apply(t, k1, k2);
    }

    static double easeOut(EasingFunc2 f, double t, float k1, float k2) {
        return 1 - f.apply(1 - t, k1, k2);
    }

    static double easeInOut(EasingFunc2 f, double t, float k1, float k2) {
        return t < 0.5 ? f.apply(2 * t, k1, k2) / 2 : 1 - f.apply(2 - 2 * t, k1, k2) / 2;
    }

    @FunctionalInterface
    public interface EasingFunc1 {
        double apply(double t, float p1);
    }

    @FunctionalInterface
    public interface EasingFunc2 {
        double apply(double t, float p1, float p2);
    }
}

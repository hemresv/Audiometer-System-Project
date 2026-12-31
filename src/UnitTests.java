public class UnitTests {
    public static void main(String[] args) {
        int failures = 0;
        if (!testCalibrationKnown()) failures++;
        if (!testCalibrationUnknown()) failures++;
        if (!testHughsonImmutability()) failures++;

        System.out.println("Tests run: 3, failures: " + failures);
        if (failures > 0) System.exit(1);
    }

    static boolean testCalibrationKnown() {
        var opt = CalibrationMath.calculateDPeak(1000, 0);
        boolean ok = opt.isPresent() && opt.getAsDouble() > 0;
        System.out.println("testCalibrationKnown: " + ok + " -> " + (opt.isPresent() ? opt.getAsDouble() : -1));
        return ok;
    }

    static boolean testCalibrationUnknown() {
        var opt = CalibrationMath.calculateDPeak(123, 0);
        boolean ok = !opt.isPresent();
        System.out.println("testCalibrationUnknown: " + ok);
        return ok;
    }

    static boolean testHughsonImmutability() {
        HearingTestState s = HearingTestState.initial();
        HearingTestState s2 = HughsonWestlake.step(s, Response.HEARD);
        boolean ok = s != s2 && s.thresholds().isEmpty();
        System.out.println("testHughsonImmutability: " + ok);
        return ok;
    }
}

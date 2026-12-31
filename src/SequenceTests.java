import java.util.List;
import java.util.Collections;
import java.util.Map;

/** Deterministic regression tests for the course prototype, without a serial port. */
public class SequenceTests {
    public static void main(String[] args) {
        Response heard = Response.HEARD;
        Response missed = Response.NO_RESPONSE;
        HearingTestState first = HughsonWestlake.run(List.of(heard, missed, heard));
        check(first.thresholds().isEmpty() && first.currentDb() == 25, "one ascending hit");

        HearingTestState second = HughsonWestlake.run(
            List.of(heard, missed, heard, missed, missed, heard));
        check(second.thresholds().equals(Map.of(1000, 35))
            && second.currentFrequency() == 2000 && second.currentDb() == 40,
            "second ascending hit and frequency change");

        HearingTestState silent = HughsonWestlake.run(Collections.nCopies(102, missed));
        check(silent.completed() && silent.thresholds().isEmpty(), "no responses");
        System.out.println("Sequence tests passed: 3");
    }

    private static void check(boolean passed, String label) {
        if (!passed) throw new AssertionError(label);
    }
}

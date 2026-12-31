import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/*
 * ============================================================================
 *  İçerik:
 *    - Response            : hasta yanıtı (enum)
 *    - HearingTestState    : DEĞİŞMEZ (immutable) test durumu (record)
 *    - HughsonWestlake     : SAF FONKSİYONEL eşik algoritması
 *    - Iec60645            : IEC 60645-1 uyum doğrulaması (map/filter/reduce)
 *    - CalibrationMath     : dB HL -> DAC değeri saf hesabı (Optional ile hata yön.)
 * ============================================================================
 */

/** Hastanın bir ses sunumuna yanıtı. */
enum Response {
    HEARD,
    NO_RESPONSE
}

/**
 * Testin o anki durumu — DEĞİŞMEZ (immutable) record.
 * İçindeki Map'ler Map.of/Map.copyOf ile değiştirilemez. Hiçbir metot mevcut
 * nesneyi değiştirmez; her geçiş yeni bir HearingTestState üretir.
 */
record HearingTestState(
        int freqIndex,
        int currentDb,
        Map<Integer, Integer> ascendingHits,
        boolean lastWasAscending,
        Map<Integer, Integer> thresholds,
        boolean completed
) {
    static HearingTestState initial() {
        return new HearingTestState(0, HughsonWestlake.START_DB,
                Map.of(), false, Map.of(), false);
    }

    /** O an test edilen frekans (Hz); completed ise -1. */
    int currentFrequency() {
        if (completed || freqIndex >= HughsonWestlake.FREQUENCIES.length) return -1;
        return HughsonWestlake.FREQUENCIES[freqIndex];
    }
}

/**
 * Hughson-Westlake eşik algoritmasının SAF FONKSİYONEL çekirdeği.
 * Kural: duyunca -10 dB, duymayınca +5 dB; yükselen denemede aynı seviyede
 * 2 "duydum" => eşik. Frekans aralığı 250–8000 Hz.
 */
final class HughsonWestlake {

    static final int[] FREQUENCIES = {1000, 2000, 4000, 8000, 500, 250};
    static final int START_DB = 40;
    static final int STEP_DOWN = 10;
    static final int STEP_UP = 5;
    static final int MIN_DB = -10;
    static final int MAX_DB = 120;
    static final int RESPONSES_FOR_THRESHOLD = 2;

    private HughsonWestlake() {}

    /** Algoritmanın tek adımı (SAF FONKSİYON): yeni durum döndürür. */
    static HearingTestState step(HearingTestState s, Response r) {
        if (s.completed()) return s;
        return (r == Response.HEARD) ? onHeard(s) : onNoResponse(s);
    }

    /** Yanıt dizisini reduce ile katlar (map/filter/reduce). */
    static HearingTestState run(List<Response> responses) {
        return responses.stream()
                .reduce(HearingTestState.initial(), HughsonWestlake::step, (a, b) -> b);
    }

    private static HearingTestState onHeard(HearingTestState s) {
        if (s.lastWasAscending()) {
            int hits = s.ascendingHits().getOrDefault(s.currentDb(), 0) + 1;
            Map<Integer, Integer> newHits = put(s.ascendingHits(), s.currentDb(), hits);
            if (hits >= RESPONSES_FOR_THRESHOLD) {
                Map<Integer, Integer> newThr = put(s.thresholds(), s.currentFrequency(), s.currentDb());
                return advanceFrequency(s, newThr);
            }
            return new HearingTestState(s.freqIndex(), clamp(s.currentDb() - STEP_DOWN),
                    newHits, false, s.thresholds(), false);
        }
        return new HearingTestState(s.freqIndex(), clamp(s.currentDb() - STEP_DOWN),
                s.ascendingHits(), false, s.thresholds(), false);
    }

    private static HearingTestState onNoResponse(HearingTestState s) {
        if (s.currentDb() >= MAX_DB) {
            return advanceFrequency(s, s.thresholds()); // ölçülemeyen eşik, kaydetmeden ilerle
        }
        return new HearingTestState(s.freqIndex(), clamp(s.currentDb() + STEP_UP),
                s.ascendingHits(), true, s.thresholds(), false);
    }

    private static HearingTestState advanceFrequency(HearingTestState s, Map<Integer, Integer> thr) {
        int next = s.freqIndex() + 1;
        boolean done = next >= FREQUENCIES.length;
        return new HearingTestState(done ? s.freqIndex() : next,
                START_DB, Map.of(), false, thr, done);
    }

    private static Map<Integer, Integer> put(Map<Integer, Integer> base, int k, int v) {
        Map<Integer, Integer> c = new HashMap<>(base);
        c.put(k, v);
        return Map.copyOf(c); // değiştirilemez kopya
    }

    private static int clamp(int db) {
        return Math.max(MIN_DB, Math.min(MAX_DB, db));
    }
}

/** IEC 60645-1 uyum doğrulaması — saf fonksiyonlar, map/filter/reduce. */
final class Iec60645 {

    static final int MIN_FREQ = 250;
    static final int MAX_FREQ = 8000;
    static final int MIN_DB = -10;
    static final int MAX_DB = 120;

    private Iec60645() {}

    static boolean frequenciesInRange(Collection<Integer> freqs) {
        return freqs.stream().allMatch(f -> f >= MIN_FREQ && f <= MAX_FREQ);
    }

    static boolean thresholdsInRange(Collection<Integer> dbValues) {
        return dbValues.stream().allMatch(db -> db >= MIN_DB && db <= MAX_DB);
    }

    static List<String> findViolations(Map<Integer, Integer> thresholds) {
        return thresholds.entrySet().stream()
                .filter(e -> e.getKey() < MIN_FREQ || e.getKey() > MAX_FREQ
                        || e.getValue() < MIN_DB || e.getValue() > MAX_DB)
                .map(e -> "IEC60645 ihlali: " + e.getKey() + " Hz @ " + e.getValue() + " dB")
                .collect(Collectors.toList());
    }

    static boolean isCompliant(Map<Integer, Integer> thresholds) {
        return findViolations(thresholds).isEmpty();
    }

    static boolean stepSequenceValid(List<Integer> levels) {
        return IntStream.range(1, levels.size())
                .map(i -> levels.get(i) - levels.get(i - 1))
                .allMatch(d -> d == -HughsonWestlake.STEP_DOWN || d == HughsonWestlake.STEP_UP);
    }

    static double pureToneAverage(Map<Integer, Integer> thresholds) {
        return IntStream.of(500, 1000, 2000)
                .filter(thresholds::containsKey)
                .map(thresholds::get)
                .average().orElse(0.0);
    }
}

/** dB HL -> DAC dijital değeri saf hesabı; bilinmeyen frekansta Optional ile uyarır. */
final class CalibrationMath {
    private static final Map<Integer, Double> RETSPL_MAP = Map.of(
            250, 25.5,
            500, 11.5,
            1000, 7.0,
            2000, 9.0,
            4000, 9.5,
            8000, 13.0
    );
    private static final double L_SENS = 75.0;
    private static final double V_REF = 5.0;
    private static final int DAC_MAX = 4095;

    private CalibrationMath() {}

    /**
     * Saf hesap: bilinmeyen frekans için OptionalDouble.empty() döner.
     */
    static OptionalDouble calculateDPeak(int frequency, int dbHL) {
        Double retSpl = RETSPL_MAP.get(frequency);
        if (retSpl == null) return OptionalDouble.empty();
        double lSpl = dbHL + retSpl;
        double vOut = Math.pow(10, (lSpl - L_SENS) / 20.0);
        double vPeak = vOut * Math.sqrt(2);
        return OptionalDouble.of((vPeak / V_REF) * DAC_MAX);
    }
}

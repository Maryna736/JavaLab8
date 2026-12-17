import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ParallelMonteCarloPi {

    private static final long ITERATIONS = 1_000_000_000L;
    private static final long SEED = 42L;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: java ParallelMonteCarloPi <threads>");
            System.exit(1);
        }
        int threads = Integer.parseInt(args[0]);
        if (threads < 1) {
            System.err.println("Number of threads must be >= 1");
            System.exit(1);
        }

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Long>> futures = new ArrayList<>();

        // Кожен потік отримує власний незалежний генератор (split від одного зерна),
        // тому немає конкуренції за спільний Random.
        SplittableRandom root = new SplittableRandom(SEED);
        long base = ITERATIONS / threads;
        long remainder = ITERATIONS % threads;

        long start = System.nanoTime();

        for (int i = 0; i < threads; i++) {
            final long count = base + (i < remainder ? 1 : 0);
            final SplittableRandom rnd = root.split();
            futures.add(pool.submit((Callable<Long>) () -> countInside(rnd, count)));
        }

        long inside = 0;
        for (Future<Long> f : futures) {
            inside += f.get();
        }
        pool.shutdown();

        double timeMs = (System.nanoTime() - start) / 1_000_000.0;
        double pi = 4.0 * inside / ITERATIONS;

        System.out.printf(Locale.US, "PI is %.5f%n", pi);
        System.out.printf(Locale.US, "THREADS %d%n", threads);
        System.out.printf(Locale.US, "ITERATIONS %,d%n", ITERATIONS);
        System.out.printf(Locale.US, "TIME %.2fms%n", timeMs);
    }

    private static long countInside(SplittableRandom rnd, long n) {
        long inside = 0;
        for (long i = 0; i < n; i++) {
            double x = rnd.nextDouble();
            double y = rnd.nextDouble();
            if (x * x + y * y <= 1.0) {
                inside++;
            }
        }
        return inside;
    }
}

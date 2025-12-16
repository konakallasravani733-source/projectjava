public class CountdownTimer implements TimerService {

    private long end;

    public CountdownTimer(int minutes) {
        end = System.currentTimeMillis() + minutes * 60_000;
    }

    @Override
    public void start() {
        System.out.println("⏱ Timer started");
    }

    @Override
    public boolean isExpired() {
        return System.currentTimeMillis() > end;
    }
}
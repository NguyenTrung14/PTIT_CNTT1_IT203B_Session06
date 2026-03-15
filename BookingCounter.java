package ex5;

import java.util.List;
import java.util.Random;

class BookingCounter implements Runnable {
    private String name;
    private List<TicketPool> pools;
    private Random random = new Random();

    public BookingCounter(String name, List<TicketPool> pools) {
        this.name = name;
        this.pools = pools;
    }

    private boolean systemStillHasWork() {
        for (TicketPool pool : pools) {
            if (pool.hasAvailableTicket() || pool.hasHeldTicket()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void run() {
        while (systemStillHasWork()) {
            TicketPool pool = pools.get(random.nextInt(pools.size()));
            boolean vip = random.nextBoolean();

            Ticket ticket = pool.holdTicket(vip, name);

            if (ticket != null) {
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    return;
                }

                pool.sellHeldTicket(ticket, name);
            } else {
                try {
                    Thread.sleep(300);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }

        System.out.println(name + ": Da dung vi he thong het ve");
    }
}
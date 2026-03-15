package ex5;

import java.util.List;

class TimeoutManager implements Runnable {
    private List<TicketPool> pools;

    public TimeoutManager(List<TicketPool> pools) {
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
            for (TicketPool pool : pools) {
                pool.releaseExpiredTickets();
            }

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
        }

        System.out.println("TimeoutManager: Da dung vi he thong het ve");
    }
}
package ex5;

import java.util.ArrayList;
import java.util.List;

class TicketPool {
    private String roomName;
    private List<Ticket> tickets;

    public TicketPool(String roomName, int capacity) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();

        for (int i = 1; i <= capacity; i++) {
            String id = roomName + "-" + String.format("%03d", i);
            tickets.add(new Ticket(id, roomName));
        }
    }

    public synchronized Ticket holdTicket(boolean vip, String counterName) {
        for (Ticket t : tickets) {
            if (!t.isSold() && !t.isHeld()) {
                t.hold(vip);
                System.out.println(counterName + ": Da giu ve " + t.getTicketId() + (vip ? " (VIP)" : "") + ". Thanh toan trong 5s");
                return t;
            }
        }
        return null;
    }

    public synchronized void sellHeldTicket(Ticket t, String counterName) {
        if (t == null) return;

        if (t.isHeld() && !t.isSold()) {
            t.sell();
            System.out.println(counterName + ": Thanh toan thanh cong ve " + t.getTicketId());
        }
    }

    public synchronized void releaseExpiredTickets() {
        long now = System.currentTimeMillis();

        for (Ticket t : tickets) {
            if (t.isHeld() && now > t.getHoldExpiryTime()) {
                System.out.println("TimeoutManager: Ve " + t.getTicketId() + " het han giu, tra lai kho");
                t.release();
            }
        }
    }

    public synchronized boolean hasAvailableTicket() {
        for (Ticket t : tickets) {
            if (!t.isSold() && !t.isHeld()) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean hasHeldTicket() {
        for (Ticket t : tickets) {
            if (t.isHeld()) {
                return true;
            }
        }
        return false;
    }

    public String getRoomName() {
        return roomName;
    }
}

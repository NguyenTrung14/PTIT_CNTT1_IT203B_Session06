package ex4;

import java.util.ArrayList;
import java.util.List;

class Ticket {
    private String ticketId;
    private String roomName;
    private boolean isSold;

    public Ticket(String ticketId, String roomName) {
        this.ticketId = ticketId;
        this.roomName = roomName;
        this.isSold = false;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getRoomName() {
        return roomName;
    }

    public boolean isSold() {
        return isSold;
    }

    public void setSold(boolean sold) {
        isSold = sold;
    }
}

class TicketPool {
    private String roomName;
    private List<Ticket> tickets;

    public TicketPool(String roomName, int totalTickets) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();

        for (int i = 1; i <= totalTickets; i++) {
            String ticketId = roomName + "-" + String.format("%03d", i);
            tickets.add(new Ticket(ticketId, roomName));
        }
    }

    public String getRoomName() {
        return roomName;
    }

    public Ticket getUnsoldTicket() {
        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                return ticket;
            }
        }
        return null;
    }

    public int getRemainingTickets() {
        int count = 0;
        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                count++;
            }
        }
        return count;
    }

    public void returnTicket(Ticket ticket) {
        if (ticket != null) {
            ticket.setSold(false);
        }
    }
}

class SafeBookingCounter implements Runnable {
    private String counterName;
    private TicketPool roomA;
    private TicketPool roomB;

    public SafeBookingCounter(String counterName, TicketPool roomA, TicketPool roomB) {
        this.counterName = counterName;
        this.roomA = roomA;
        this.roomB = roomB;
    }

    public boolean sellCombo() {
        TicketPool firstLock;
        TicketPool secondLock;

        if (roomA.getRoomName().compareTo(roomB.getRoomName()) < 0) {
            firstLock = roomA;
            secondLock = roomB;
        } else {
            firstLock = roomB;
            secondLock = roomA;
        }

        synchronized (firstLock) {
            synchronized (secondLock) {
                Ticket ticketA = roomA.getUnsoldTicket();
                Ticket ticketB = roomB.getUnsoldTicket();

                if (ticketA == null) {
                    System.out.println(counterName + ": Het ve phong A, ban combo that bai");
                    return false;
                }

                if (ticketB == null) {
                    System.out.println(counterName + ": Het ve phong B, ban combo that bai");
                    return false;
                }

                ticketA.setSold(true);
                ticketB.setSold(true);

                System.out.println(counterName + " ban combo thanh cong: " + ticketA.getTicketId() + " & " + ticketB.getTicketId());
                return true;
            }
        }
    }

    @Override
    public void run() {
        while (true) {
            boolean success = sellCombo();
            if (!success) {
                break;
            }

            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}

public class ex4 {
    public static void main(String[] args) {
        TicketPool roomA = new TicketPool("A", 3);
        TicketPool roomB = new TicketPool("B", 3);

        SafeBookingCounter counter1 = new SafeBookingCounter("Quay 1", roomA, roomB);
        SafeBookingCounter counter2 = new SafeBookingCounter("Quay 2", roomA, roomB);

        Thread t1 = new Thread(counter1);
        Thread t2 = new Thread(counter2);

        t1.start();
        t2.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("Ve con lai phong A: " + roomA.getRemainingTickets());
        System.out.println("Ve con lai phong B: " + roomB.getRemainingTickets());
    }
}
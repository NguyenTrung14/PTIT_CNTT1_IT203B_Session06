package ex1;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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

    @Override
    public String toString() {
        return ticketId + " - " + roomName;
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

    public synchronized Ticket sellTicket() {
        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                ticket.setSold(true);
                return ticket;
            }
        }
        return null;
    }

    public synchronized int getRemainingTickets() {
        int count = 0;
        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                count++;
            }
        }
        return count;
    }

    public synchronized boolean hasAvailableTickets() {
        return getRemainingTickets() > 0;
    }

    public String getRoomName() {
        return roomName;
    }
}

class BookingCounter implements Runnable {
    private String counterName;
    private TicketPool roomA;
    private TicketPool roomB;
    private int soldCount;
    private Random random;

    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB) {
        this.counterName = counterName;
        this.roomA = roomA;
        this.roomB = roomB;
        this.soldCount = 0;
        this.random = new Random();
    }

    public int getSoldCount() {
        return soldCount;
    }

    public String getCounterName() {
        return counterName;
    }

    @Override
    public void run() {
        while (roomA.hasAvailableTickets() || roomB.hasAvailableTickets()) {
            boolean chooseRoomA = random.nextBoolean();
            Ticket soldTicket = null;

            if (chooseRoomA) {
                System.out.println(counterName + " dang thu ban ve phong A");
                soldTicket = roomA.sellTicket();

                if (soldTicket == null) {
                    System.out.println("Phong A het ve, " + counterName + " chuyen sang phong B");
                    soldTicket = roomB.sellTicket();
                }
            } else {
                System.out.println(counterName + " dang thu ban ve phong B");
                soldTicket = roomB.sellTicket();

                if (soldTicket == null) {
                    System.out.println("Phong B het ve, " + counterName + " chuyen sang phong A");
                    soldTicket = roomA.sellTicket();
                }
            }

            if (soldTicket != null) {
                soldCount++;
                System.out.println(counterName + " da ban ve " + soldTicket.getTicketId());
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println(counterName + " bi gian doan");
            }
        }
    }
}

public class ex1 {
    public static void main(String[] args) {
        TicketPool roomA = new TicketPool("A", 10);
        TicketPool roomB = new TicketPool("B", 10);

        BookingCounter counter1 = new BookingCounter("Quay 1", roomA, roomB);
        BookingCounter counter2 = new BookingCounter("Quay 2", roomA, roomB);

        Thread t1 = new Thread(counter1);
        Thread t2 = new Thread(counter2);

        t1.start();
        t2.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Main bi gian doan");
        }

        System.out.println("\nKet thuc chuong trinh");
        System.out.println(counter1.getCounterName() + " ban duoc: " + counter1.getSoldCount() + " ve");
        System.out.println(counter2.getCounterName() + " ban duoc: " + counter2.getSoldCount() + " ve");
        System.out.println("Ve con lai phong A: " + roomA.getRemainingTickets());
        System.out.println("Ve con lai phong B: " + roomB.getRemainingTickets());
    }
}
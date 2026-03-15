package ex3;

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
}

class TicketPool {
    private String roomName;
    private List<Ticket> tickets;
    private int nextTicketNumber;
    private boolean supplierFinished;

    public TicketPool(String roomName, int totalTickets) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();
        this.nextTicketNumber = 1;
        this.supplierFinished = false;
        addTickets(totalTickets);
    }

    public synchronized Ticket sellTicket(String counterName) {
        while (getRemainingTicketsUnsafe() == 0 && !supplierFinished) {
            System.out.println(counterName + ": Het ve phong " + roomName + ", dang cho...");
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }

        if (getRemainingTicketsUnsafe() == 0 && supplierFinished) {
            return null;
        }

        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                ticket.setSold(true);
                return ticket;
            }
        }

        return null;
    }

    public synchronized void addTickets(int count) {
        for (int i = 0; i < count; i++) {
            String ticketId = roomName + "-" + String.format("%03d", nextTicketNumber);
            tickets.add(new Ticket(ticketId, roomName));
            nextTicketNumber++;
        }
        notifyAll();
    }

    public synchronized void setSupplierFinished(boolean supplierFinished) {
        this.supplierFinished = supplierFinished;
        notifyAll();
    }

    public synchronized boolean isSupplierFinished() {
        return supplierFinished;
    }

    public synchronized int getRemainingTickets() {
        return getRemainingTicketsUnsafe();
    }

    private int getRemainingTicketsUnsafe() {
        int count = 0;
        for (Ticket ticket : tickets) {
            if (!ticket.isSold()) {
                count++;
            }
        }
        return count;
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
        while (true) {
            boolean chooseRoomA = random.nextBoolean();
            Ticket soldTicket;

            if (chooseRoomA) {
                soldTicket = roomA.sellTicket(counterName);

                if (soldTicket == null) {
                    soldTicket = roomB.sellTicket(counterName);
                }
            } else {
                soldTicket = roomB.sellTicket(counterName);

                if (soldTicket == null) {
                    soldTicket = roomA.sellTicket(counterName);
                }
            }

            if (soldTicket == null) {
                boolean roomAFinished = roomA.getRemainingTickets() == 0 && roomA.isSupplierFinished();
                boolean roomBFinished = roomB.getRemainingTickets() == 0 && roomB.isSupplierFinished();

                if (roomAFinished && roomBFinished) {
                    break;
                }

                continue;
            }

            soldCount++;
            System.out.println(counterName + " da ban ve " + soldTicket.getTicketId());

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println(counterName + " bi gian doan");
                break;
            }
        }
    }
}

class TicketSupplier implements Runnable {
    private TicketPool roomA;
    private TicketPool roomB;
    private int supplyCount;
    private int interval;
    private int rounds;

    public TicketSupplier(TicketPool roomA, TicketPool roomB, int supplyCount, int interval, int rounds) {
        this.roomA = roomA;
        this.roomB = roomB;
        this.supplyCount = supplyCount;
        this.interval = interval;
        this.rounds = rounds;
    }

    @Override
    public void run() {
        for (int i = 1; i <= rounds; i++) {
            try {
                Thread.sleep(interval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Nha cung cap bi gian doan");
                return;
            }

            roomA.addTickets(supplyCount);
            System.out.println("Nha cung cap: Da them " + supplyCount + " ve vao phong A");

            roomB.addTickets(supplyCount);
            System.out.println("Nha cung cap: Da them " + supplyCount + " ve vao phong B");
        }

        roomA.setSupplierFinished(true);
        roomB.setSupplierFinished(true);
    }
}

public class ex3 {
    public static void main(String[] args) {
        TicketPool roomA = new TicketPool("A", 10);
        TicketPool roomB = new TicketPool("B", 10);

        TicketSupplier supplier = new TicketSupplier(roomA, roomB, 3, 3000, 3);
        BookingCounter counter1 = new BookingCounter("Quay 1", roomA, roomB);
        BookingCounter counter2 = new BookingCounter("Quay 2", roomA, roomB);

        Thread supplierThread = new Thread(supplier);
        Thread t1 = new Thread(counter1);
        Thread t2 = new Thread(counter2);

        supplierThread.start();
        t1.start();
        t2.start();

        try {
            supplierThread.join();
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
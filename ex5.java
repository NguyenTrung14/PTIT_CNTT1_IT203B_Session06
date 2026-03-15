package ex5;

import java.util.Arrays;
import java.util.List;

public class ex5 {

    public static void main(String[] args) throws InterruptedException {
        TicketPool roomA = new TicketPool("A", 5);
        TicketPool roomB = new TicketPool("B", 6);
        TicketPool roomC = new TicketPool("C", 7);

        List<TicketPool> pools = Arrays.asList(roomA, roomB, roomC);

        Thread t1 = new Thread(new BookingCounter("Quay 1", pools));
        Thread t2 = new Thread(new BookingCounter("Quay 2", pools));
        Thread t3 = new Thread(new BookingCounter("Quay 3", pools));
        Thread t4 = new Thread(new BookingCounter("Quay 4", pools));
        Thread t5 = new Thread(new BookingCounter("Quay 5", pools));
        Thread timeout = new Thread(new TimeoutManager(pools));

        t1.start();
        t2.start();
        t3.start();
        t4.start();
        t5.start();
        timeout.start();

        t1.join();
        t2.join();
        t3.join();
        t4.join();
        t5.join();
        timeout.join();

        System.out.println("Ket thuc chuong trinh");
    }
}

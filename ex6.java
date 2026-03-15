import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

class TicketType {
    private String name;
    private double price;
    private boolean comboEnabled;

    public TicketType(String name, double price, boolean comboEnabled) {
        this.name = name;
        this.price = price;
        this.comboEnabled = comboEnabled;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public boolean isComboEnabled() {
        return comboEnabled;
    }
}

class CinemaRoom {
    private String roomName;
    private int totalTickets;
    private int availableTickets;
    private int soldTickets;
    private double revenue;

    public CinemaRoom(String roomName, int totalTickets) {
        this.roomName = roomName;
        this.totalTickets = totalTickets;
        this.availableTickets = totalTickets;
        this.soldTickets = 0;
        this.revenue = 0;
    }

    public synchronized boolean sellTicket(TicketType ticketType) {
        if (availableTickets > 0) {
            availableTickets--;
            soldTickets++;
            revenue += ticketType.getPrice();

            if (ticketType.isComboEnabled()) {
                revenue += 50000;
            }
            return true;
        }
        return false;
    }

    public synchronized void addTickets(int amount) {
        totalTickets += amount;
        availableTickets += amount;
    }

    public synchronized int getAvailableTickets() {
        return availableTickets;
    }

    public synchronized int getSoldTickets() {
        return soldTickets;
    }

    public synchronized int getTotalTickets() {
        return totalTickets;
    }

    public synchronized double getRevenue() {
        return revenue;
    }

    public String getRoomName() {
        return roomName;
    }
}

class CinemaSystem {
    private final List<CinemaRoom> rooms = new ArrayList<>();
    private final List<String> soldLogs = new ArrayList<>();
    private final List<TicketType> ticketTypes = new ArrayList<>();
    private final Map<Integer, Integer> soldByHour = new TreeMap<>();

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);

    private ExecutorService counterExecutor;
    private ScheduledExecutorService scheduler;

    private int counterCount;
    private int sellingSpeedMs = 1000;
    private boolean comboEnabled = true;

    private final Object pauseLock = new Object();
    private final Random random = new Random();

    public void initialize(int roomCount, int ticketsPerRoom, int counterCount) {
        rooms.clear();
        soldLogs.clear();
        soldByHour.clear();
        ticketTypes.clear();

        this.counterCount = counterCount;

        for (int i = 0; i < roomCount; i++) {
            char roomChar = (char) ('A' + i);
            rooms.add(new CinemaRoom("Phòng " + roomChar, ticketsPerRoom));
        }

        ticketTypes.add(new TicketType("Vé thường", 200000, false));
        ticketTypes.add(new TicketType("Vé VIP", 250000, comboEnabled));

        running.set(true);
        paused.set(false);
    }

    public void startSimulation() {
        if (!running.get()) {
            System.out.println("Hệ thống chưa được khởi tạo.");
            return;
        }

        counterExecutor = Executors.newFixedThreadPool(counterCount);
        scheduler = Executors.newScheduledThreadPool(3);

        for (int i = 1; i <= counterCount; i++) {
            counterExecutor.submit(new BookingCounter(i, this));
        }

        scheduler.scheduleAtFixedRate(new SupplierTask(this), 10, 10, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(new TimeoutManager(this), 5, 5, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(new DeadlockDetector(), 8, 8, TimeUnit.SECONDS);

        System.out.println("Đã khởi tạo hệ thống với " + rooms.size() + " phòng, "
                + getTotalAvailableTickets() + " vé, " + counterCount + " quầy");
    }

    public void pauseSimulation() {
        paused.set(true);
        System.out.println("Đã tạm dừng tất cả quầy bán vé.");
    }

    public void resumeSimulation() {
        synchronized (pauseLock) {
            paused.set(false);
            pauseLock.notifyAll();
        }
        System.out.println("Đã tiếp tục hoạt động.");
    }

    public void stopSimulation() {
        running.set(false);
        paused.set(false);

        synchronized (pauseLock) {
            pauseLock.notifyAll();
        }

        if (counterExecutor != null) {
            counterExecutor.shutdownNow();
        }

        if (scheduler != null) {
            scheduler.shutdownNow();
        }

        System.out.println("Đang dừng hệ thống...");
    }

    public void waitIfPaused() {
        synchronized (pauseLock) {
            while (paused.get() && running.get()) {
                try {
                    pauseLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getSellingSpeedMs() {
        return sellingSpeedMs;
    }

    public void setSellingSpeedMs(int sellingSpeedMs) {
        this.sellingSpeedMs = sellingSpeedMs;
    }

    public void setComboEnabled(boolean comboEnabled) {
        this.comboEnabled = comboEnabled;
        ticketTypes.clear();
        ticketTypes.add(new TicketType("Vé thường", 200000, false));
        ticketTypes.add(new TicketType("Vé VIP", 250000, comboEnabled));
    }

    public boolean sellRandomTicket(int counterId) {
        List<CinemaRoom> availableRooms = new ArrayList<>();
        for (CinemaRoom room : rooms) {
            if (room.getAvailableTickets() > 0) {
                availableRooms.add(room);
            }
        }

        if (availableRooms.isEmpty()) {
            return false;
        }

        CinemaRoom chosenRoom = availableRooms.get(random.nextInt(availableRooms.size()));
        TicketType chosenTicket = ticketTypes.get(random.nextInt(ticketTypes.size()));

        boolean sold = chosenRoom.sellTicket(chosenTicket);
        if (sold) {
            String log = "Quầy " + counterId + " bán 1 " + chosenTicket.getName() + " tại "
                    + chosenRoom.getRoomName() + " lúc " + LocalDateTime.now();
            synchronized (soldLogs) {
                soldLogs.add(log);
            }

            int hour = LocalDateTime.now().getHour();
            synchronized (soldByHour) {
                soldByHour.put(hour, soldByHour.getOrDefault(hour, 0) + 1);
            }

            System.out.println(log);
            return true;
        }
        return false;
    }

    public void addTicketsToRoom(String roomName, int amount) {
        for (CinemaRoom room : rooms) {
            if (room.getRoomName().equalsIgnoreCase(roomName)) {
                room.addTickets(amount);
                System.out.println("Đã thêm " + amount + " vé vào " + room.getRoomName());
                return;
            }
        }
        System.out.println("Không tìm thấy phòng.");
    }

    public void printStatistics() {
        DecimalFormat df = new DecimalFormat("#,###");
        System.out.println("\n=== THỐNG KÊ HIỆN TẠI ===");
        double totalRevenue = 0;

        for (CinemaRoom room : rooms) {
            System.out.println(room.getRoomName() + ": Đã bán " + room.getSoldTickets()
                    + "/" + room.getTotalTickets() + " vé");
            totalRevenue += room.getRevenue();
        }

        System.out.println("Tổng doanh thu: " + df.format(totalRevenue) + " VNĐ");

        System.out.println("\n--- Vé bán theo giờ ---");
        synchronized (soldByHour) {
            if (soldByHour.isEmpty()) {
                System.out.println("Chưa có dữ liệu.");
            } else {
                for (Map.Entry<Integer, Integer> entry : soldByHour.entrySet()) {
                    System.out.println("Giờ " + entry.getKey() + ": " + entry.getValue() + " vé");
                }
            }
        }

        System.out.println("\n--- Danh sách vé đã bán ---");
        synchronized (soldLogs) {
            if (soldLogs.isEmpty()) {
                System.out.println("Chưa bán vé nào.");
            } else {
                for (String log : soldLogs) {
                    System.out.println(log);
                }
            }
        }
    }

    public int getTotalAvailableTickets() {
        int total = 0;
        for (CinemaRoom room : rooms) {
            total += room.getAvailableTickets();
        }
        return total;
    }

    public List<CinemaRoom> getRooms() {
        return rooms;
    }
}

class BookingCounter implements Runnable {
    private final int counterId;
    private final CinemaSystem system;

    public BookingCounter(int counterId, CinemaSystem system) {
        this.counterId = counterId;
        this.system = system;
    }

    @Override
    public void run() {
        System.out.println("Quầy " + counterId + " bắt đầu bán vé...");
        while (system.isRunning()) {
            system.waitIfPaused();

            if (!system.isRunning()) {
                break;
            }

            boolean sold = system.sellRandomTicket(counterId);

            if (!sold) {
                System.out.println("Quầy " + counterId + ": Hết vé để bán.");
                break;
            }

            try {
                Thread.sleep(system.getSellingSpeedMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}

class SupplierTask implements Runnable {
    private final CinemaSystem system;
    private final AtomicInteger roomIndex = new AtomicInteger(0);

    public SupplierTask(CinemaSystem system) {
        this.system = system;
    }

    @Override
    public void run() {
        if (!system.isRunning()) {
            return;
        }

        List<CinemaRoom> rooms = system.getRooms();
        if (rooms.isEmpty()) {
            return;
        }

        int index = roomIndex.getAndIncrement() % rooms.size();
        CinemaRoom room = rooms.get(index);
        room.addTickets(2);

        System.out.println("Supplier bổ sung 2 vé cho " + room.getRoomName());
    }
}

class TimeoutManager implements Runnable {
    private final CinemaSystem system;

    public TimeoutManager(CinemaSystem system) {
        this.system = system;
    }

    @Override
    public void run() {
        if (!system.isRunning()) {
            return;
        }
        System.out.println("TimeoutManager đang kiểm tra vé giữ chỗ quá hạn...");
    }
}

class DeadlockDetector implements Runnable {
    @Override
    public void run() {
        detectDeadlock();
    }

    public static void detectDeadlock() {
        System.out.println("Đang quét deadlock...");
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        long[] deadlockedThreads = threadMXBean.findDeadlockedThreads();

        if (deadlockedThreads != null && deadlockedThreads.length > 0) {
            System.out.println("Phát hiện deadlock!");
            ThreadInfo[] threadInfos = threadMXBean.getThreadInfo(deadlockedThreads, true, true);
            for (ThreadInfo info : threadInfos) {
                System.out.println(info);
            }
        } else {
            System.out.println("Không phát hiện deadlock.");
        }
    }
}

public class ex6 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        CinemaSystem system = new CinemaSystem();
        boolean started = false;

        while (true) {
            System.out.println("\n===== MENU MÔ PHỎNG RẠP CHIẾU PHIM =====");
            System.out.println("1. Bắt đầu mô phỏng");
            System.out.println("2. Tạm dừng mô phỏng");
            System.out.println("3. Tiếp tục mô phỏng");
            System.out.println("4. Thêm vé vào phòng");
            System.out.println("5. Xem thống kê");
            System.out.println("6. Phát hiện deadlock");
            System.out.println("7. Thoát");
            System.out.print("Chọn chức năng: ");

            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (Exception e) {
                System.out.println("Vui lòng nhập số hợp lệ.");
                continue;
            }

            switch (choice) {
                case 1:
                    if (started) {
                        System.out.println("Mô phỏng đã được bắt đầu trước đó.");
                        break;
                    }

                    try {
                        System.out.print("Nhập số phòng: ");
                        int roomCount = Integer.parseInt(scanner.nextLine());

                        System.out.print("Nhập số vé mỗi phòng: ");
                        int ticketsPerRoom = Integer.parseInt(scanner.nextLine());

                        System.out.print("Nhập số quầy: ");
                        int counterCount = Integer.parseInt(scanner.nextLine());

                        System.out.print("Nhập tốc độ bán vé (ms): ");
                        int speed = Integer.parseInt(scanner.nextLine());

                        System.out.print("Bật combo? (true/false): ");
                        boolean combo = Boolean.parseBoolean(scanner.nextLine());

                        system.initialize(roomCount, ticketsPerRoom, counterCount);
                        system.setSellingSpeedMs(speed);
                        system.setComboEnabled(combo);
                        system.startSimulation();

                        started = true;
                    } catch (Exception e) {
                        System.out.println("Dữ liệu nhập không hợp lệ.");
                    }
                    break;

                case 2:
                    if (!started) {
                        System.out.println("Bạn chưa bắt đầu mô phỏng.");
                    } else {
                        system.pauseSimulation();
                    }
                    break;

                case 3:
                    if (!started) {
                        System.out.println("Bạn chưa bắt đầu mô phỏng.");
                    } else {
                        system.resumeSimulation();
                    }
                    break;

                case 4:
                    if (!started) {
                        System.out.println("Bạn chưa bắt đầu mô phỏng.");
                        break;
                    }
                    System.out.print("Nhập tên phòng (ví dụ: Phòng A): ");
                    String roomName = scanner.nextLine();
                    System.out.print("Nhập số vé cần thêm: ");
                    try {
                        int amount = Integer.parseInt(scanner.nextLine());
                        system.addTicketsToRoom(roomName, amount);
                    } catch (Exception e) {
                        System.out.println("Số lượng vé không hợp lệ.");
                    }
                    break;

                case 5:
                    if (!started) {
                        System.out.println("Bạn chưa bắt đầu mô phỏng.");
                    } else {
                        system.printStatistics();
                    }
                    break;

                case 6:
                    DeadlockDetector.detectDeadlock();
                    break;

                case 7:
                    if (started) {
                        system.stopSimulation();
                    }
                    System.out.println("Kết thúc chương trình.");
                    return;

                default:
                    System.out.println("Lựa chọn không hợp lệ.");

            }
            scanner.close();
        }
    }
}
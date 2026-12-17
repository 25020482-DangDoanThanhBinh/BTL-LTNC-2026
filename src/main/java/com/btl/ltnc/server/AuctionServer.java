package com.btl.ltnc.server;

import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.dao.InMemoryUserDao;
import com.btl.ltnc.domain.Admin;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.SnipePolicy;
import com.btl.ltnc.service.AuctionObserver;
import com.btl.ltnc.service.AuctionScheduler;
import com.btl.ltnc.service.AuctionService;
import com.btl.ltnc.service.AuthService;
import com.btl.ltnc.service.UserService;
import com.btl.ltnc.storage.DataStorage;
import com.btl.ltnc.storage.Snapshot;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Nhan ket noi va phat su kien; dong vai Observer cua AuctionService. */
public class AuctionServer implements AuctionObserver {
    public static final int PORT = 8888;

    private final int port;
    private final InMemoryUserDao userDao = new InMemoryUserDao();
    private final InMemoryAuctionDao auctionDao = new InMemoryAuctionDao();
    private final AuctionService auctionService;
    private final AuthService authService = new AuthService(userDao);
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Persistence persistence;
    private final CommandRouter router;
    private AuctionScheduler scheduler;
    private ServerSocket serverSocket;

    public AuctionServer(int port, DataStorage storage) throws IOException {
        this(port, storage, SnipePolicy.DEFAULT);
    }

    /** Cho phep test doi luat gia han; chay that luon dung SnipePolicy.DEFAULT. */
    public AuctionServer(int port, DataStorage storage, SnipePolicy snipePolicy) throws IOException {
        this.port = port;
        this.auctionService = new AuctionService(auctionDao, snipePolicy);
        Snapshot snapshot = storage.load();
        persistence = new Persistence(storage, userDao, auctionDao);
        if (snapshot == null) {
            seed();
            persistence.markDirty();
            persistence.flush();
        } else {
            snapshot.users().forEach(userDao::save);
            snapshot.auctions().forEach(auctionDao::save);
            persistence.markDirty(); // ghi lai de mat khau cu (neu co) duoc luu duoi dang bam
        }
        startDemoAuction();
        router = new CommandRouter(auctionService, authService, new UserService(userDao), persistence::markDirty);
        auctionService.addObserver(this);
    }

    /** Chay server voi -Dauction.demoMinutes=3 de co them mot phien dang chay, ket thuc sau 3 phut. */
    private void startDemoAuction() {
        int minutes = Integer.getInteger("auction.demoMinutes", 0);
        if (minutes <= 0) {
            return;
        }
        Seller seller = userDao.findAll().stream().filter(Seller.class::isInstance).map(Seller.class::cast)
                .findFirst().orElse(null);
        if (seller == null) {
            System.err.println("[Server] Không có tài khoản người bán để tạo phiên demo");
            return;
        }
        try {
            Auction demo = auctionService.createAuction(seller, "ELECTRONICS",
                    new ItemSpec("Phiên demo " + minutes + " phút", "Tạo bởi cờ auction.demoMinutes", 10_000_000,
                            Map.of("brand", "Demo", "warrantyMonths", "0")),
                    500_000, LocalDateTime.now().plusMinutes(minutes));
            auctionService.startAuction(demo.getAuctionId());
            persistence.markDirty();
            System.out.println("[Server] Đã tạo phiên demo " + demo.getAuctionId() + " (" + minutes + " phút)");
        } catch (Exception ex) {
            System.err.println("[Server] Không tạo được phiên demo: " + ex.getMessage());
        }
    }

    private void seed() {
        Seller seller = new Seller("U01", "nguoiban", "1234", "seller@gmail.com");
        userDao.save(seller);
        userDao.save(new Bidder("U02", "nguoimua1", "1234", "b1@gmail.com", 100_000_000));
        userDao.save(new Bidder("U03", "nguoimua2", "1234", "b2@gmail.com", 150_000_000));
        userDao.save(new Admin("U04", "admin", "1234", "admin@gmail.com"));
        try {
            Auction first = auctionService.createAuction(seller, "ELECTRONICS",
                    new ItemSpec("MacBook Pro M3", "Máy đẹp 99%", 30_000_000,
                            Map.of("brand", "Apple", "warrantyMonths", "12")),
                    500_000, LocalDateTime.now().plusHours(4));
            auctionService.createAuction(seller, "ART",
                    new ItemSpec("Tranh sơn dầu cổ", "Phong cảnh Việt Nam", 15_000_000,
                            Map.of("artist", "Tô Ngọc Vân", "yearCreated", "1960")),
                    500_000, LocalDateTime.now().plusHours(6));
            auctionService.startAuction(first.getAuctionId());
        } catch (Exception ex) {
            throw new IllegalStateException("Không tạo được dữ liệu mẫu", ex);
        }
    }

    public void startAsync() throws IOException {
        serverSocket = new ServerSocket(port);
        scheduler = new AuctionScheduler(auctionService);
        pool.execute(this::acceptLoop);
        System.out.println("[Server] Đang chạy tại cổng " + getLocalPort());
    }

    private void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, router, clients::remove);
                clients.add(handler);
                pool.execute(handler);
            } catch (IOException ex) {
                if (!serverSocket.isClosed()) {
                    System.err.println("[Server] Lỗi kết nối: " + ex.getMessage());
                }
            }
        }
    }

    private void broadcast(Event event) {
        persistence.markDirty();
        clients.stream().filter(ClientHandler::isLoggedIn).forEach(c -> c.send(event));
    }

    @Override
    public void onNewBid(String auctionId, String bidderName, double amount) {
        broadcast(new Event.BidPlaced(auctionId, bidderName, amount));
    }

    @Override
    public void onAuctionChanged(Auction auction) {
        broadcast(new Event.AuctionChanged(DtoMapper.toDto(auction)));
    }

    @Override
    public void onAuctionDeleted(String auctionId) {
        broadcast(new Event.AuctionDeleted(auctionId));
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // dang tat server
        }
        if (scheduler != null) {
            scheduler.close();
        }
        clients.forEach(ClientHandler::close);
        pool.shutdownNow();
        persistence.close();
    }

    public int getLocalPort() {
        return serverSocket.getLocalPort();
    }

    public AuctionService getAuctionService() {
        return auctionService;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public static void main(String[] args) throws IOException {
        AuctionServer server = new AuctionServer(PORT, new DataStorage(Path.of("data", "auction_data.dat")));
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.startAsync();
        try {
            Thread.currentThread().join();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}

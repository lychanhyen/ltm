package quizgame.server.service;

import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

import quizgame.common.NetConfig;
import quizgame.common.dto.PlayerStat;
import quizgame.rmi.StatsService;
import quizgame.server.ServerContext;

public class StatsServiceImpl extends UnicastRemoteObject implements StatsService {

    private static final long serialVersionUID = 1L;

    private transient ServerContext ctx;

    public StatsServiceImpl(ServerContext ctx) throws RemoteException {
        super(NetConfig.RMI_OBJECT_PORT);
        this.ctx = ctx;
    }

    @Override
    public int totalGames() throws RemoteException {
        try {
            return ctx.gameDao().totalGames();
        } catch (Exception e) {
            throw new RemoteException("Không đọc được database: " + e.getMessage());
        }
    }

    @Override
    public int bestScore() throws RemoteException {
        try {
            return ctx.gameDao().bestScore();
        } catch (Exception e) {
            throw new RemoteException("Không đọc được database: " + e.getMessage());
        }
    }

    @Override
    public List<PlayerStat> topPlayers(int limit) throws RemoteException {
        try {
            return ctx.gameDao().topPlayers(limit);
        } catch (Exception e) {
            throw new RemoteException("Không đọc được database: " + e.getMessage());
        }
    }

    public static void start(ServerContext ctx) throws Exception {
        System.setProperty("java.rmi.server.hostname", NetConfig.firstIpv4());
        LocateRegistry.createRegistry(NetConfig.RMI_PORT);
        Naming.rebind("rmi://127.0.0.1:" + NetConfig.RMI_PORT + "/" + NetConfig.RMI_NAME,
                new StatsServiceImpl(ctx));
    }
}

package quizgame.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import quizgame.common.dto.PlayerStat;

public interface StatsService extends Remote {

    int totalGames() throws RemoteException;

    int bestScore() throws RemoteException;

    List<PlayerStat> topPlayers(int limit) throws RemoteException;
}

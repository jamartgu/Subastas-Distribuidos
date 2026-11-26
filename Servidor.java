
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

public class Servidor{
    public static final int MIN_JUGADORES = 2;
    public static final int PUERTO = 5555;
    
    public static void main(String[] args) {
        ExecutorService poolSubasta = Executors.newFixedThreadPool(1); //Solo queremos una partida
        // Contador para controlar número de pools creados
        int CONTADOR=0;
        List<Socket> listaJugadores = new ArrayList<>();
        Subasta subasta = new Subasta(listaJugadores);

        try(ServerSocket ss = new ServerSocket(PUERTO)){
            while(true){
                while (listaJugadores.size() <= MIN_JUGADORES ){ //Para empezar la subasta
                    Socket cliente = ss.accept();
                    listaJugadores.add(cliente);
                }
                poolSubasta.execute(subasta);
                Socket cliente = ss.accept();
                listaJugadores.add(cliente);
                
            }




        } catch(Exception e){
            e.printStackTrace();
        }
    }
}
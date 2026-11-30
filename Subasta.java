import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Subasta implements Runnable{
    
    private List<Socket> listaJugadores;
    private Map<String, Integer> listaObjetos;

    public Subasta(List<Socket> jugadores, Map<String,Integer> listaObjetos) {
		this.listaJugadores = jugadores;
        this.listaObjetos = listaObjetos;
	}

	@Override
    public void run() {
        ExecutorService pool = Executors.newFixedThreadPool(Servidor.NUMEROJUGADORES);
        CyclicBarrier barrera = new CyclicBarrier(Servidor.NUMEROJUGADORES);
        try {

            for(int i=0;i<Servidor.NUMEROJUGADORES;i++){
                pool.execute(new AtenderJugador(listaJugadores.get(i), this.listaObjetos, barrera)); 
            }
            
            


        } catch(Exception e){
            e.printStackTrace();
        } finally{
            pool.shutdown();
        }
    }
    
}

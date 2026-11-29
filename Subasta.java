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
        try {

            ExecutorService pool = Executors.newFixedThreadPool(5);

            BufferedReader  [] entradas = new BufferedReader[5];
            PrintWriter [] salidas = new PrintWriter[5];
            
            for (int i=0;i<5;i++){
                entradas[i] = new BufferedReader(new InputStreamReader(listaJugadores.get(i).getInputStream()));
                salidas[i] = new PrintWriter(new OutputStreamWriter(listaJugadores.get(i).getOutputStream()) , true );
            } 
            for(int i=0;i<5;i++){
                pool.execute(new AtenderJugador(listaJugadores.get(i), this)); 
            }
            
            


        } catch(IOException e){
            e.printStackTrace();
        }
    }
    
}

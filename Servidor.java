
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

public class Servidor{
    public static final int PUERTO = 5555;
    private static final String rutaFicheroXML = ""; 
    
    public static void main(String[] args) {
    	
    	// Primero tendriamos que leer el XML de trasteros, almacenar los objetos en una List<Trastero> y pasarselo a Subasta
    	
    	ExecutorService pool = Executors.newCachedThreadPool();
    	List<Object> trasteros = new ArrayList<>(); //Esta lista sera para almacenar los objetos Trasteros del XML
    	Subasta subasta = new Subasta(trasteros);
 
        try(ServerSocket ss = new ServerSocket(PUERTO)){
            while(true){
                try {
                	Socket s = ss.accept();
                	pool.execute(new AtenderJugador(s, subasta));
                }catch(IOException e) {
                	e.printStackTrace();
                }
            }

        } catch(IOException e){
            e.printStackTrace();
            pool.shutdown();
        } 
    }
}
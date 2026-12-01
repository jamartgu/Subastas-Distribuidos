import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Timer;
import java.util.TimerTask;


public class Subasta implements Runnable{
    
    private List<Socket> listaJugadores;
    private Map<String, Integer> listaObjetos;
    private int pujaActual;
    private String ganadorActual;
    private boolean subastaActiva;
    private List<AtenderJugador> manejadores = Collections.synchronizedList(new ArrayList<>());

    //Hilo temporizador
    private Timer timer;

    public Subasta(List<Socket> jugadores, Map<String,Integer> listaObjetos) {
		this.listaJugadores = jugadores;
        this.listaObjetos = listaObjetos;
        this.pujaActual = 100;
        this.ganadorActual = null;
        this.subastaActiva = true;
	}
    

	@Override
    public void run() {
        ExecutorService pool = Executors.newFixedThreadPool(Servidor.NUMEROJUGADORES);
        CyclicBarrier barrera = new CyclicBarrier(Servidor.NUMEROJUGADORES);
        try {

            for(int i=0;i<Servidor.NUMEROJUGADORES;i++){
            	AtenderJugador aj = new AtenderJugador(listaJugadores.get(i), barrera, this);
            	manejadores.add(aj); // Para saber que hilos estan activos y poder enviarles a ellos los mensajes
                pool.execute(aj); 
            }
            

        } catch(Exception e){
            e.printStackTrace();
        } finally{
            pool.shutdown();
        }
    }
	
	public void difundir(String mensaje) {
		for(AtenderJugador aj: manejadores) {
			aj.enviarMensaje(mensaje);
		}
	}
	
	public synchronized void procesarPuja(String nombre, int cantidad, AtenderJugador aj) {
		
		if(this.subastaActiva) {
			if(nombre.equals(this.ganadorActual)) {
				aj.enviarMensaje("Ahora mismo estas ganando la subasta");
			}
			else if(cantidad <= this.pujaActual) {
				aj.enviarMensaje("Tu valor introducido no supera a la puja ganadora. Introducir un valor mayor que "+ this.pujaActual);
			}
			else {
				pujaActual = cantidad;
				ganadorActual = nombre;
                reiniciarTemporizador();
				difundir(nombre + " va ganando la subasta! Nueva puja establecida en " + cantidad + " euros. ¿Alguien da más?");
			}
		}
	}

    private void reiniciarTemporizador(){
        //Si ya había uno, lo cancelamos
        if (timer!=null){
            timer.cancel();
        }
        timer = new Timer();
        //Aviso subasta
        timer.schedule(new TimerTask() {
            public void run(){
                avisoSubasta();
            }
        }, 10000);
        //Finalizar la subasta
        timer.schedule(new TimerTask() {
            public void run(){
                finalizarSubasta();
            }
        }, 15000);
    }

    private synchronized void avisoSubasta() {
        if (!subastaActiva) return;
        difundir("\n¡¡QUEDAN 5 SEGUNDOS!!\n");

    }

    private synchronized void finalizarSubasta() {
        if (!subastaActiva) return;
        
        subastaActiva = false;
        difundir("--- ¡TIEMPO TERMINADO! ---");
        if (ganadorActual.equals("Nadie")) {
            difundir("Nadie ha pujado por el contenedor. Subasta sin asignar.");
        } else {
            difundir("Ganador: " + this.ganadorActual + " por " + this.pujaActual + "EUR");
        }
        
        if (timer!= null){
            timer.cancel();
        }
    }
	
	// Getters y Setters
	
	public synchronized int getPujaActual() {
    	return this.pujaActual;
    }
    
	public synchronized List<Socket> getListaJugadores() {
		return listaJugadores;
	}

	public void setListaJugadores(List<Socket> listaJugadores) {
		this.listaJugadores = listaJugadores;
	}

	public synchronized Map<String, Integer> getListaObjetos() {
		return listaObjetos;
	}

	public void setListaObjetos(Map<String, Integer> listaObjetos) {
		this.listaObjetos = listaObjetos;
	}

	public synchronized String getGanadorActual() {
		return ganadorActual;
	}

	public void setGanadorActual(String ganadorActual) {
		this.ganadorActual = ganadorActual;
	}

	public synchronized boolean isSubastaActiva() {
		return subastaActiva;
	}

	public void setSubastaActiva(boolean subastaActiva) {
		this.subastaActiva = subastaActiva;
	}

	public void setPujaActual(int pujaActual) {
		this.pujaActual = pujaActual;
	}
    
}

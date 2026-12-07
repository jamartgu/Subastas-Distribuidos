import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Timer;
import java.util.TimerTask;


public class Subasta implements Runnable{

    // Tiempos (en milisegundos) desde la última puja, o desde que se abren las pujas
    private static final long MS_AVISO = 10000;
    private static final long MS_FIN = 15000;

    private List<Socket> listaJugadores;
    private Map<String, Integer> listaObjetos;
    private final int valorTotal;     // Suma de los valores del XML
    private int pujaActual;
    private String ganadorActual;     // null mientras nadie haya pujado
    private boolean subastaActiva;
    private boolean pujasAbiertas;
    private List<AtenderJugador> manejadores = Collections.synchronizedList(new ArrayList<>());
    private final Set<String> nombres = new HashSet<>();
    private final CyclicBarrier barrera;

    //Hilo temporizador
    private Timer timer;

    public Subasta(List<Socket> jugadores, Map<String,Integer> listaObjetos) {
		this.listaJugadores = jugadores;
        this.listaObjetos = listaObjetos;
        int suma = 0;
        for (int valor : listaObjetos.values()) {
            suma += valor;
        }
        this.valorTotal = suma;
        this.pujaActual = suma / 2; // Precio de salida: la mitad del valor real del contenedor
        this.ganadorActual = null;
        this.subastaActiva = true;
        this.pujasAbiertas = false;
        this.barrera = new CyclicBarrier(jugadores.size());
	}


	@Override
    public void run() {
        ExecutorService pool = Executors.newFixedThreadPool(listaJugadores.size());
        try {
            // Primero creamos todos los manejadores y después los lanzamos, para que
            // difundir() y abortar() lleguen a todos aunque alguno falle nada más empezar
            for(Socket s : listaJugadores){
            	manejadores.add(new AtenderJugador(s, barrera, this));
            }
            synchronized (manejadores) {
                for (AtenderJugador aj : manejadores) {
                    pool.execute(aj);
                }
            }
        } catch(Exception e){
            e.printStackTrace();
        } finally{
            pool.shutdown();
        }
    }

	public void difundir(String mensaje) {
		synchronized (manejadores) {
			for(AtenderJugador aj: manejadores) {
				aj.enviarMensaje(mensaje);
			}
		}
	}

	// Devuelve un nombre único dentro de la subasta: si "Ana" ya existe, devuelve "Ana2", "Ana3"...
	public synchronized String registrarNombre(String pedido) {
		String nombre = pedido;
		int n = 2;
		while (!nombres.add(nombre)) {
			nombre = pedido + n;
			n++;
		}
		return nombre;
	}

	// La llaman todos los jugadores al acabar la inspección; solo la primera arranca el temporizador
	public synchronized void abrirPujas() {
		if (pujasAbiertas || !subastaActiva) return;
		pujasAbiertas = true;
		reiniciarTemporizador();
	}

	public synchronized void procesarPuja(String nombre, int cantidad, AtenderJugador aj) {

		if(!this.subastaActiva) return;

		if(!this.pujasAbiertas) {
			aj.enviarMensaje("Todavía no se puede pujar.");
		}
		else if(nombre.equals(this.ganadorActual)) {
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
        }, MS_AVISO);
        //Finalizar la subasta
        timer.schedule(new TimerTask() {
            public void run(){
                finalizarSubasta();
            }
        }, MS_FIN);
    }

    private synchronized void avisoSubasta() {
        if (!subastaActiva) return;
        difundir("\n¡¡QUEDAN " + (MS_FIN - MS_AVISO) / 1000 + " SEGUNDOS!!\n");

    }

    private synchronized void finalizarSubasta() {
        if (!subastaActiva) return;

        subastaActiva = false;
        if (timer!= null){
            timer.cancel();
        }

        difundir("--- ¡TIEMPO TERMINADO! ---");
        if (ganadorActual == null) {
            difundir("Nadie ha pujado por el contenedor. Subasta sin asignar.");
        } else {
            difundir("Ganador: " + this.ganadorActual + " por " + this.pujaActual + " EUR");
        }

        // Revelamos lo que valía de verdad el contenedor
        difundir("Valor real del contenedor:");
        for (Map.Entry<String, Integer> objeto : listaObjetos.entrySet()) {
            difundir("  - " + objeto.getKey() + ": " + objeto.getValue() + " EUR");
        }
        difundir("Total: " + valorTotal + " EUR");

        if (ganadorActual != null) {
            int balance = valorTotal - pujaActual;
            if (balance >= 0) {
                difundir(ganadorActual + " gana " + balance + " EUR con el contenedor.");
            } else {
                difundir(ganadorActual + " pierde " + (-balance) + " EUR con el contenedor.");
            }
        }

        cerrarConexiones();
    }

    // Cancela la subasta (p. ej. un jugador se desconecta antes de empezar) y desbloquea a todos
    public synchronized void abortar(String motivo) {
        if (!subastaActiva) return;

        subastaActiva = false;
        if (timer != null) {
            timer.cancel();
        }
        difundir(motivo);
        barrera.reset(); // Los que estén esperando en la barrera reciben BrokenBarrierException
        cerrarConexiones();
    }

    // Al cerrar los sockets, los hilos bloqueados en readLine() salen con una excepción y terminan
    private void cerrarConexiones() {
        synchronized (manejadores) {
            for (AtenderJugador aj : manejadores) {
                aj.cerrar();
            }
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

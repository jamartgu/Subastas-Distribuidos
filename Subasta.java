import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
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
    
    private static final long MS_PRESUBASTA = 10000; 
    private static final long MS_ENTRE_CONTENEDORES = 15000; 

    private List<Socket> listaJugadores;
    private final List<Map<String, Integer>> contenedores;
    private int indice; // Posicion de la lista del contenedor que este en subasta en ese momento
    private Map<String, Integer> actual; // Objetos del contenedor actual
    private int valorTotal;     // Suma de los valores del XML
    private int pujaActual;
    private String ganadorActual;     // null mientras nadie haya pujado
    private boolean subastaActiva;
    private boolean pujasAbiertas;
    private boolean iniciada;
    private List<AtenderJugador> manejadores = Collections.synchronizedList(new ArrayList<>());
    private final Set<String> nombres = new HashSet<>();
    private final CyclicBarrier barrera;
    private final Map<String, Integer> beneficios = new HashMap<>(); // Dinero total ganado por cada jugador
    private static final double DESVIACION_PRECIO = 120.0; //El contenedor abre con una desviación random de x desde su precio medio.
    private static final int PRECIO_MINIMO = 50;
    private final Random random = new Random();
    private static final int SALDO_MAXIMO = 800; // Dinero máximo que puede gastar cada jugador en toda la partida
    private final Map<String, Integer> saldos = new HashMap<>(); // Dinero que le queda a cada jugador para pujar

    //Hilo temporizador
    private Timer timer;

    public Subasta(List<Socket> jugadores, List<Map<String,Integer>> listaObjetos) {
		this.listaJugadores = jugadores;
        this.contenedores= listaObjetos;
        this.indice = 0;
        this.subastaActiva = true;
        this.pujasAbiertas = false;
        this.iniciada = false;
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
		beneficios.put(nombre, 0);
		saldos.put(nombre, SALDO_MAXIMO);
		return nombre;
	}
	
	// Se llama despues de haber pasado la barrera
	public synchronized void empezar() {
		if (iniciada) return;
		iniciada = true;
		abrirContenedor();
	}

    private synchronized void abrirContenedor() {
        if (!subastaActiva) return;

        actual = contenedores.get(indice);
        valorTotal = 0;
        for (int valor : actual.values()) {
            valorTotal += valor;
        }

        // Precio de salida aleatorio: normal con media = mitad del valor y desviación típica 200,
        // así los jugadores no pueden deducir el valor real a partir del precio de salida
        double aleatorio = valorTotal / 2.0 + random.nextGaussian() * DESVIACION_PRECIO;
        pujaActual = Math.max(PRECIO_MINIMO, (int) Math.round(aleatorio));

        ganadorActual = null;
        pujasAbiertas = false;

        difundir("\n         CONTENEDOR " + (indice + 1) + " DE " + contenedores.size() + "\n");
        difundir("El contenedor contiene: ");
        int contador = 1;
        for (String nombre : actual.keySet()) {
            difundir(contador + ". " + nombre);
            contador++;
        }
        difundir("Tenéis " + MS_PRESUBASTA / 1000 + " segundos para inspeccionarlo. ¡Aún no se puede pujar!");

        programar(new TimerTask() {
            public void run() {
                abrirPujas();
            }
        }, MS_PRESUBASTA);
    }
	
	
	private synchronized void abrirPujas() {
		if (pujasAbiertas || !subastaActiva) return;
		pujasAbiertas = true;
		difundir("\n¡SE ABREN LAS PUJAS! ¿Quién quiere empezar?");
		difundir("Precio de salida: " + pujaActual + " EUR.");
		difundir("Recordad: cada jugador tiene " + SALDO_MAXIMO + " EUR como máximo para toda la partida.");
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
		else if(cantidad > saldos.get(nombre)) {
			aj.enviarMensaje("No puedes pujar " + cantidad + " EUR: solo te quedan " + saldos.get(nombre) + " EUR para pujar.");
		}
		else {
			pujaActual = cantidad;
			ganadorActual = nombre;
            reiniciarTemporizador();
			difundir(nombre + " va ganando la subasta! Nueva puja establecida en " + cantidad + " euros. ¿Alguien da más?");
		}
	}
	
	// Se crea un timer nuevo cada vez ya que uno que haya sido cancelado no admite tareas
	private void programar(TimerTask tarea, long ms) {
       if (timer != null) {
            timer.cancel();
        }
        timer = new Timer();
        timer.schedule(tarea, ms);
	}
	
    private void reiniciarTemporizador(){
	   programar(new TimerTask() {
          public void run(){
              avisoSubasta();
          }
       }, MS_AVISO);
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
        if (!subastaActiva || !pujasAbiertas) return;

        pujasAbiertas = false;
        if (timer!= null){
            timer.cancel();
        }

        difundir("    ¡TIEMPO TERMINADO!");
        if (ganadorActual == null) {
            difundir("Nadie ha pujado por el contenedor. Subasta sin asignar.");
        } else {
            difundir("Ganador: " + this.ganadorActual + " por " + this.pujaActual + " EUR.");
        }

        // Revelamos lo que valía de verdad el contenedor
        difundir("Valor real del contenedor:");
        for (Map.Entry<String, Integer> objeto : actual.entrySet()) {
            difundir("  - " + objeto.getKey() + ": " + objeto.getValue() + " EUR.");
        }
        difundir("Total: " + valorTotal + " EUR.");

        if (ganadorActual != null) {
            int balance = valorTotal - pujaActual;
            beneficios.put(ganadorActual, beneficios.get(ganadorActual) + balance); 
            saldos.put(ganadorActual, saldos.get(ganadorActual) - pujaActual); // Lo pagado sale de su saldo
            if (balance >= 0) {
                difundir(ganadorActual + " gana " + balance + " EUR con el contenedor.");
            } else {
                difundir(ganadorActual + " pierde " + (-balance) + " EUR con el contenedor.");
            }
            difundir("A " + ganadorActual + " le quedan " + saldos.get(ganadorActual) + " EUR para pujar.");
        }
        
        indice++;
        if (indice < contenedores.size()) {
            difundir("\nEl siguiente contenedor se abre en " + MS_ENTRE_CONTENEDORES / 1000 + " segundos...");
            programar(new TimerTask() {
                public void run() {
                    abrirContenedor();
                }
            }, MS_ENTRE_CONTENEDORES);
        } else {
            subastaActiva = false;
            difundir("\n   ¡SE HAN SUBASTADO TODOS LOS CONTENEDORES! FIN DE LA SUBASTA  \n");
            mostrarResultados();
            cerrarConexiones();
        }
    }
    
    private void mostrarResultados() {
        difundir("\n        RANKING DE LA PARTIDA  \n");

        Map<String, Integer> pendientes = new HashMap<>(beneficios); // Copia para ir quitando jugadores
        int posicion = 1;
        while (!pendientes.isEmpty()) {
            // Buscamos el jugador que más ha ganado de los que quedan
            String mejor = null;
            for (String nombre : pendientes.keySet()) {
                if (mejor == null || pendientes.get(nombre) > pendientes.get(mejor)) {
                    mejor = nombre;
                }
            }
            difundir(posicion + ". " + mejor + ": " + pendientes.get(mejor) + " EUR");
            pendientes.remove(mejor);
            posicion++;
        }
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
    
	synchronized public List<Socket> getListaJugadores() {
		return listaJugadores;
	}


	public void setListaJugadores(List<Socket> listaJugadores) {
		this.listaJugadores = listaJugadores;
	}


	public int getIndice() {
		return indice;
	}


	public void setIndice(int indice) {
		this.indice = indice;
	}


	synchronized public Map<String, Integer> getActual() {
		return actual;
	}


	public void setActual(Map<String, Integer> actual) {
		this.actual = actual;
	}


	synchronized public int getValorTotal() {
		return valorTotal;
	}


	public void setValorTotal(int valorTotal) {
		this.valorTotal = valorTotal;
	}


	synchronized public int getPujaActual() {
		return pujaActual;
	}


	public void setPujaActual(int pujaActual) {
		this.pujaActual = pujaActual;
	}


	synchronized public String getGanadorActual() {
		return ganadorActual;
	}


	public void setGanadorActual(String ganadorActual) {
		this.ganadorActual = ganadorActual;
	}


	synchronized public boolean isSubastaActiva() {
		return subastaActiva;
	}


	public void setSubastaActiva(boolean subastaActiva) {
		this.subastaActiva = subastaActiva;
	}


	public boolean isPujasAbiertas() {
		return pujasAbiertas;
	}


	public void setPujasAbiertas(boolean pujasAbiertas) {
		this.pujasAbiertas = pujasAbiertas;
	}


	synchronized public List<Map<String, Integer>> getContenedores() {
		return contenedores;
	}


	public Set<String> getNombres() {
		return nombres;
	}

}

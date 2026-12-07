import java.io.*;
import java.net.Socket;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class AtenderJugador implements Runnable {

	private static final int SEGUNDOS_ESPERA_NOMBRES = 60;
	private static final int SEGUNDOS_INSPECCION = 20;

	private final Socket s;
	private CyclicBarrier barrera;
	private Subasta subasta;
	private volatile PrintWriter pw;

	public AtenderJugador(Socket s,  CyclicBarrier barrera, Subasta subasta) {
		this.s = s;
		this.barrera = barrera;
		this.subasta = subasta;
	}

	@Override
	public void run() {
		boolean empezada = false; // true cuando todos han pasado la barrera
		try(Socket s = this.s;
			BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
			PrintWriter out = new PrintWriter( new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true))
			{
				this.pw = out;

				//Para que empiecen todos a la vez después de que todos escriban su nombre
				enviarMensaje("Escribe tu nombre:");
				String nombre = br.readLine();
				while (nombre != null && nombre.trim().isEmpty()) {
					enviarMensaje("El nombre no puede estar vacío. Escribe tu nombre:");
					nombre = br.readLine();
				}
				if (nombre == null) { // El cliente se ha desconectado antes de dar su nombre
					subasta.abortar("Un jugador se ha desconectado antes de empezar. Subasta cancelada.");
					return;
				}

				String pedido = nombre.trim();
				nombre = subasta.registrarNombre(pedido);
				if (!nombre.equals(pedido)) {
					enviarMensaje("El nombre " + pedido + " ya está cogido. Te llamarás " + nombre + ".");
				}
				enviarMensaje("Hola " + nombre + ", esperando a que el resto de jugadores escriba su nombre...");
				System.out.println("Jugador conectado: " + nombre);

				try {
					barrera.await(SEGUNDOS_ESPERA_NOMBRES, TimeUnit.SECONDS); //Cuando lleguen todos aquí sigue.
				} catch (TimeoutException | BrokenBarrierException e) {
					subasta.abortar("No todos los jugadores han escrito su nombre a tiempo. Subasta cancelada.");
					return;
				}
				empezada = true;

				int CONTADOR=1;
				enviarMensaje("El contenedor contiene: ");
				for (String key: subasta.getListaObjetos().keySet()){
					enviarMensaje(CONTADOR + ". "+ key);
					CONTADOR++;
				}

				// Temporizador antes de la primera puja para leer el contenedor.
				enviarMensaje("Tenéis " + SEGUNDOS_INSPECCION + " segundos para inspeccionarlo. ¡Aún no se puede pujar!");
				TimeUnit.SECONDS.sleep(SEGUNDOS_INSPECCION);

				// Descartamos lo que el jugador haya escrito durante la inspección
				while (br.ready()) {
					br.readLine();
				}

				if (!subasta.isSubastaActiva()) return;
				enviarMensaje("\n¡SE ABREN LAS PUJAS! ¿Quién se anima a empezar?");
				enviarMensaje("\nPrecio de salida: " + subasta.getPujaActual() + " EUR. Hay que pujar más que eso.");
				subasta.abrirPujas(); // Solo el primero que llegue arranca el temporizador


				String linea;
				int puja = 0;
				while(subasta.isSubastaActiva() && (linea = br.readLine()) != null) {
					try {
						puja = Integer.parseInt(linea.trim());
						subasta.procesarPuja(nombre, puja, this);
					}catch(NumberFormatException nfe) {
						enviarMensaje("Error, introduce un numero de puja válido.");
					}

				}

		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (IOException e) {
			// Si la subasta ya ha terminado, la excepción es porque hemos cerrado nosotros el socket
			if (subasta.isSubastaActiva()) {
				System.out.println("Se ha perdido la conexión con un jugador: " + e.getMessage());
				if (!empezada) {
					subasta.abortar("Un jugador se ha desconectado antes de empezar. Subasta cancelada.");
				}
			}
		}

	}

	public synchronized void enviarMensaje(String mensaje) {
		if(pw!=null) {
			pw.println(mensaje);
		}
	}

	// Cierra la conexión con el jugador (desbloquea el readLine() de run())
	public void cerrar() {
		try {
			s.close();
		} catch (IOException e) {
			// Ya estaba cerrado
		}
	}

}

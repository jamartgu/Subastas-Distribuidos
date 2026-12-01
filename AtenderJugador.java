import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;

public class AtenderJugador implements Runnable {

	private Socket s;
	private CyclicBarrier barrera;
	private Subasta subasta;
	private PrintWriter pw;  
	
	public AtenderJugador(Socket s,  CyclicBarrier barrera, Subasta subasta) {
		this.s = s;
		this.barrera = barrera;
		this.subasta = subasta;
	}

	@Override
	public void run() {
		try(Socket s = this.s;
			BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
			PrintWriter out = new PrintWriter( new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true))
			{
				this.pw = out;

				//Para que empiecen todos a la vez después de que todos escriban su nombre
				pw.println("Escribe tu nombre:");
				String nombre = br.readLine();
				System.out.println("Jugador conectado: " + nombre);

				barrera.await(); //Cuando lleguen todos aquí sigue.

				int CONTADOR=1;
				enviarMensaje("El contenedor contiene: ");
				for (String key: subasta.getListaObjetos().keySet()){
					enviarMensaje(CONTADOR + ". "+ key);
					CONTADOR++;
				}
				enviarMensaje("¿Quien se anima a arrancar la puja?");
				
				int pujaInicial = subasta.getPujaActual();
				enviarMensaje("Puja inicial: " + pujaInicial);
				
				String linea;
				int puja = 0;
				while(subasta.isSubastaActiva() && (linea = br.readLine()) != null) {
					try {
						puja = Integer.parseInt(linea.trim());
						subasta.procesarPuja(nombre, puja, this);
					}catch(NumberFormatException nfe) {
						pw.println("Error, introduce un numero de puja válido.");
					}
					
				}

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}
	
	public synchronized void enviarMensaje(String mensaje) {
		if(pw!=null) {
			pw.println(mensaje);
		}
	}

}

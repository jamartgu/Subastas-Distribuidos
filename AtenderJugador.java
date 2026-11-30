import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;

public class AtenderJugador implements Runnable {

	private Socket s;
	private Map<String, Integer> listaObjetos;
	private CyclicBarrier barrera;
	
	public AtenderJugador(Socket s, Map<String, Integer> listaObjetos, CyclicBarrier barrera) {
		this.s = s;
		this.listaObjetos = listaObjetos;
		this.barrera = barrera;
	}

	@Override
	public void run() {
		try(Socket s = this.s;
			BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
			PrintWriter pw = new PrintWriter( new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true))
			{

				//Para que empiecen todos a la vez después de que todos escriban su nombre
				pw.println("Escribe tu nombre: \n");
				String nombre = br.readLine();
				System.out.println("Jugador conectado: " + nombre);

				barrera.await(); //Cuando lleguen todos aquí sigue.

				int CONTADOR=1;
				pw.println("El contenedor contiene: \n");
				for (String key: listaObjetos.keySet()){
					pw.println(CONTADOR + ". "+ key + "\n");
					CONTADOR++;
				}

				pw.println("Puja inicial: 200EUR\n");

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}

}

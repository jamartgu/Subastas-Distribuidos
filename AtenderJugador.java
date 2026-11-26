import java.io.*;
import java.net.Socket;

public class AtenderJugador implements Runnable {

	private Socket s;
	private Subasta subasta;
	
	public AtenderJugador(Socket s, Subasta subasta) {
		this.s = s;
		this.subasta = subasta;
	}

	@Override
	public void run() {
		try(Socket s = this.s;
				BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
				PrintWriter pw = new PrintWriter( new OutputStreamWriter(s.getOutputStream(),"UTF-8"),true)){
			
			String nombre = br.readLine();
			System.out.println("Jugador conectado: " + nombre);
			
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}

}

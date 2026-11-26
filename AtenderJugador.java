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
		// TODO Auto-generated method stub
		
	}

}

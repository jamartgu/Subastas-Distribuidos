import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class Subasta implements Runnable{
    
    private List<Socket> listaJugadores;

    public Subasta(List<Socket> listaJugadores){
        this.listaJugadores=listaJugadores;
        
    }

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }
    
}

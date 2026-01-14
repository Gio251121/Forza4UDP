import java.net.*;
import java.util.*;

public class F4UDPClient {

    private int id;
    private char symbol;
    private int rows, cols;
    private int lastStateSeq = -1;
    private int myMoveSeq = 0;
    private char[][] grid;

    public void start(String name, String host, int port) throws Exception {
        DatagramSocket socket = new DatagramSocket();
        socket.setSoTimeout(3000);
        InetAddress server = InetAddress.getByName(host);

        send("JOIN " + name, socket, server, port);

        Scanner sc = new Scanner(System.in);

        while (true) {
            try {
                String msg = receive(socket);
                String[] p = msg.split(" ");

                if (p[0].equals("WELCOME")) {
                    id = Integer.parseInt(p[1]);
                    symbol = p[2].charAt(0);
                    rows = Integer.parseInt(p[3]);
                    cols = Integer.parseInt(p[4]);
                    grid = new char[rows][cols];

                    System.out.println("Sei il giocatore " + id + " (" + symbol + ")");
                }

                if (p[0].equals("STATE")) {
                    int seq = Integer.parseInt(p[1]);
                    if (seq <= lastStateSeq) continue;
                    lastStateSeq = seq;

                    int turn = Integer.parseInt(p[2]);
                    String status = p[3];
                    loadGrid(p[4]);
                    printGrid();

                    if (!status.equals("RUNNING")) {
                        System.out.println("Esito partita: " + status);
                        break;
                    }

                    if (turn == id) {
                        System.out.print("Inserisci colonna (0-" + (cols - 1) + "): ");
                        int col = sc.nextInt();
                        send("MOVE " + id + " " + myMoveSeq++ + " " + col, socket, server, port);
                    }
                }

            } catch (SocketTimeoutException e) {
                send("RESYNC " + id, socket, server, port);
            }
        }

        socket.close();
    }

    private void loadGrid(String s) {
        String[] r = s.split(";");
        for (int i = 0; i < rows; i++)
            grid[i] = r[i].toCharArray();
    }

    private void printGrid() {
        System.out.println();
        for (char[] r : grid) {
            System.out.print("| ");
            for (char c : r) System.out.print(c + " ");
            System.out.println("|");
        }
        System.out.println();
    }

    private void send(String m, DatagramSocket s, InetAddress a, int p) throws Exception {
        byte[] b = m.getBytes();
        s.send(new DatagramPacket(b, b.length, a, p));
    }

    private String receive(DatagramSocket s) throws Exception {
        byte[] b = new byte[4096];
        DatagramPacket p = new DatagramPacket(b, b.length);
        s.receive(p);
        return new String(p.getData(), 0, p.getLength()).trim();
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.out.println("Uso: F4UDPClient nome ip porta");
            return;
        }
        new F4UDPClient().start(args[0], args[1], Integer.parseInt(args[2]));
    }
}

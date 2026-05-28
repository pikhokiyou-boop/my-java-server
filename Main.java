import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class Main extends NanoHTTPD {

		public Main(int port) {
				super(port);
			}

		public static void main(String[] args) {
				String portVar = System.getenv("PORT");
				int port = (portVar != null) ? Integer.parseInt(portVar) : 8080;

				try {
						Main server = new Main(port);
						server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false);
						System.out.println("الخادم يعمل الآن على المنفذ: " + port);
					} catch (IOException ioe) {
						System.err.println("لم نتمكن من تشغيل الخادم:\n" + ioe);
					}
			}

		@Override
		public Response serve(IHTTPSession session) {
				String msg = "<html><body><h1>Hello from Java (AIDE) on Render!</h1></body></html>";
				return newFixedLengthResponse(msg);
			}
	}

class NanoHTTPD {
		private final String hostname;
		private final int myPort;
		private ServerSocket myServerSocket;
		public static final int SOCKET_READ_TIMEOUT = 5000;

		public NanoHTTPD(int port) { this(null, port); }
		public NanoHTTPD(String hostname, int port) { this.hostname = hostname; this.myPort = port; }

		public void start(int timeout, boolean daemon) throws IOException {
				this.myServerSocket = new ServerSocket();
				this.myServerSocket.setReuseAddress(true);
				this.myServerSocket.bind(this.hostname != null ? new InetSocketAddress(this.hostname, this.myPort) : new InetSocketAddress(this.myPort));

				Thread t = new Thread(new Runnable() {
							@Override
							public void run() {
									while (!myServerSocket.isClosed()) {
											try {
													// تم إصلاح الإقتران وتمرير المقبس بشكل صحيح ومتوافق مع AIDE
													final Socket socketForThread = myServerSocket.accept();
													socketForThread.setSoTimeout(SOCKET_READ_TIMEOUT);

													Thread handlingThread = new Thread(new Runnable() {
																@Override
																public void run() {
																		try {
																				InputStream inputStream = socketForThread.getInputStream();
																				OutputStream outputStream = socketForThread.getOutputStream();

																				// تم تصحيح الخطأ الإملائي لحجم المصفوفة هنا [1024]
																				byte[] buffer = new byte[1024];
																				if (inputStream.read(buffer) >= 0) {
																						Response r = serve(null);
																						outputStream.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: " + r.data.length() + "\r\n\r\n" + r.data).getBytes());
																					}
																				socketForThread.close();
																			} catch (Exception e) {}
																	}
															});
													handlingThread.start();
												} catch (IOException e) {}
										}
								}
						});
				t.setDaemon(daemon);
				t.start();
			}

		public Response serve(IHTTPSession session) { return null; }
		public static Response newFixedLengthResponse(String msg) { return new Response(msg); }
		public interface IHTTPSession {}
		public static class Response { String data; Response(String d) { this.data = d; } }
	}


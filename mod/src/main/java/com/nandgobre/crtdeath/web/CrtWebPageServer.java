package com.nandgobre.crtdeath.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CrtWebPageServer implements AutoCloseable {
	private static final String PAGE_RESOURCE = "/assets/crtdeath/web/death.html";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final HttpServer server;
	private final ExecutorService executor;
	private final byte[] page;
	private final String token;
	private final String url;
	private boolean closed;

	public CrtWebPageServer() throws IOException {
		page = readPage();
		byte[] random = new byte[16];
		RANDOM.nextBytes(random);
		token = HexFormat.of().formatHex(random);
		server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
		executor = Executors.newSingleThreadExecutor(runnable -> {
			Thread thread = new Thread(runnable, "crtdeath-page-server");
			thread.setDaemon(true);
			return thread;
		});
		server.createContext("/", this::handle);
		server.setExecutor(executor);
		startServer();
		url = "http://127.0.0.1:" + server.getAddress().getPort() + "/" + token + "/death.html";
	}

	private void startServer() throws IOException {
		Thread starter = new Thread(server::start, "crtdeath-page-server-start");
		starter.setDaemon(true);
		starter.start();
		try {
			starter.join();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			server.stop(0);
			executor.shutdownNow();
			throw new IOException("Interrupted while starting the CRT page server", e);
		}
	}

	public String url() {
		return url;
	}

	private static byte[] readPage() throws IOException {
		try (InputStream input = CrtWebPageServer.class.getResourceAsStream(PAGE_RESOURCE)) {
			if (input == null) {
				throw new IOException("Missing CRT death page resource: " + PAGE_RESOURCE);
			}
			return input.readAllBytes();
		}
	}

	private void handle(HttpExchange exchange) throws IOException {
		try (exchange) {
			String method = exchange.getRequestMethod();
			boolean head = "HEAD".equals(method);
			if (!"GET".equals(method) && !head) {
				respond(exchange, 405, new byte[0], null, head);
				return;
			}
			String expectedPath = "/" + token + "/death.html";
			if (!expectedPath.equals(exchange.getRequestURI().getPath())) {
				respond(exchange, 404, new byte[0], null, head);
				return;
			}
			respond(exchange, 200, page, "text/html; charset=utf-8", head);
		}
	}

	private static void respond(HttpExchange exchange, int status, byte[] body, String contentType, boolean head) throws IOException {
		if (contentType != null) {
			exchange.getResponseHeaders().set("Content-Type", contentType);
		}
		exchange.getResponseHeaders().set("Cache-Control", "no-store");
		exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
		if (body.length == 0) {
			exchange.sendResponseHeaders(status, -1);
			return;
		}
		exchange.getResponseHeaders().set("Content-Length", Integer.toString(body.length));
		exchange.sendResponseHeaders(status, head ? -1 : body.length);
		if (!head) {
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(body);
			}
		}
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}
		closed = true;
		server.stop(0);
		executor.shutdownNow();
	}
}

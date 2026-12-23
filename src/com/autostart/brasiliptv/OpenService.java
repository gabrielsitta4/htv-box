package com.autostart.brasiliptv;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class OpenService extends Service {
    static final String TAG = "BrasilTVHome";
    static final int PORT = 8765;
    static final String BRASIL_TV = "com.interactive.brasiliptv";
    static final int MAX_REQUEST_LINE = 512;
    static final int MAX_HEADER_LINES = 32;
    static final int HANDLER_THREADS = 4;
    static final long REQUEST_TIMEOUT_MS = 3000;
    static final long BIND_RETRY_MIN_MS = 2000;
    static final long BIND_RETRY_MAX_MS = 60000;
    Thread thread;
    volatile boolean running = true;
    volatile ServerSocket server;
    final ExecutorService handlers = Executors.newFixedThreadPool(HANDLER_THREADS);
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel("open", "HTV", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "open").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("HTV").build());
        if (thread == null) {
            thread = new Thread(new Runnable() { public void run() { serve(); } });
            thread.setDaemon(true);
            thread.start();
        }
        return START_STICKY;
    }
    @Override public void onDestroy() {
        running = false;
        try { if (server != null) server.close(); } catch (Exception e) {}
        handlers.shutdownNow();
        super.onDestroy();
    }
    void serve() {
        long retry = BIND_RETRY_MIN_MS;
        while (running) {
            try (ServerSocket s = new ServerSocket()) {
                server = s;
                if (!running) return;
                s.setReuseAddress(true);
                s.bind(new InetSocketAddress(PORT));
                retry = BIND_RETRY_MIN_MS;
                while (running) {
                    final Socket client = s.accept();
                    handlers.execute(new Runnable() { public void run() { handle(client); } });
                }
            } catch (Exception e) {
                if (!running) return;
                Log.w(TAG, "port " + PORT + ": " + e + ", retry in " + retry + " ms");
                SystemClock.sleep(retry);
                retry = Math.min(retry * 2, BIND_RETRY_MAX_MS);
            }
        }
    }
    static String readLine(Socket s, InputStream in, long deadline) throws Exception {
        StringBuilder line = new StringBuilder();
        while (line.length() < MAX_REQUEST_LINE) {
            long left = deadline - SystemClock.uptimeMillis();
            if (left <= 0) return null;
            s.setSoTimeout((int) left);
            int c;
            try { c = in.read(); } catch (SocketTimeoutException e) { return null; }
            if (c == -1 || c == '\n') break;
            line.append((char) c);
        }
        return line.toString();
    }
    static String readRequestLine(Socket s) throws Exception {
        InputStream in = new BufferedInputStream(s.getInputStream());
        long deadline = SystemClock.uptimeMillis() + REQUEST_TIMEOUT_MS;
        String request = readLine(s, in, deadline);
        for (int i = 0; request != null && i < MAX_HEADER_LINES; i++) {
            String header = readLine(s, in, deadline);
            if (header == null || header.trim().isEmpty()) break;
        }
        return request;
    }
    void handle(Socket s) {
        try {
            String line = readRequestLine(s);
            boolean asked = line != null && line.startsWith("GET /open ");
            boolean opened = asked && Settings.canDrawOverlays(this) && openBrasilTV(this);
            OutputStream o = s.getOutputStream();
            String res = opened
                ? "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nok"
                : asked
                ? "HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                : "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n";
            o.write(res.getBytes());
            o.flush();
        } catch (Throwable e) {}
        try { s.close(); } catch (Exception e) {}
    }
    static boolean openBrasilTV(Context c) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(BRASIL_TV);
        if (i == null) i = c.getPackageManager().getLeanbackLaunchIntentForPackage(BRASIL_TV);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

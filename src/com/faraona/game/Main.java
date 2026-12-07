package com.faraona.game;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.os.Bundle;
import android.view.Display;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Random;

public class Main extends Activity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        FrameLayout layout = new FrameLayout(this);
        gameView = new GameView(this);
        layout.addView(gameView);

        TextView title = new TextView(this);
        title.setText("الفراعنة");
        title.setTextColor(Color.BLACK);
        title.setTextSize(40);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(20, 20, 20, 20);
        layout.addView(title, p);

        setContentView(layout);
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.resume();
    }

    public class GameView extends SurfaceView implements SurfaceHolder.Callback {
        private GameThread thread;
        private Pharaoh pharaoh;
        private ArrayList<Obstacle> obstacles;
        private ArrayList<Ankh> ankhs;
        private int screenW, screenH;
        private long lastObstacleTime;
        private int score;
        private boolean gameOver;
        private Paint paint;
        private Random random;

        public GameView(Context context) {
            super(context);
            getHolder().addCallback(this);
            thread = new GameThread(getHolder(), this);
            setFocusable(true);
            paint = new Paint();
            random = new Random();
            obstacles = new ArrayList<>();
            ankhs = new ArrayList<>();
            score = 0;
            gameOver = false;
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            Display display = ((WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
            Point size = new Point();
            display.getSize(size);
            screenW = size.x;
            screenH = size.y;

            pharaoh = new Pharaoh(screenW / 4, screenH - 220, 100, 120);
            lastObstacleTime = System.currentTimeMillis();

            thread.setRunning(true);
            thread.start();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            boolean retry = true;
            while (retry) {
                try {
                    thread.setRunning(false);
                    thread.join();
                    retry = false;
                } catch (InterruptedException e) {}
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                if (gameOver) {
                    resetGame();
                } else {
                    pharaoh.jump();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        public void update() {
            if (gameOver) return;

            pharaoh.update();

            long now = System.currentTimeMillis();
            if (now - lastObstacleTime > 1100) {
                obstacles.add(new Obstacle(screenW + 40, screenH - 180, 70, 70));
                if (random.nextInt(3) == 0) {
                    ankhs.add(new Ankh(screenW + 40, screenH - 300, 45, 45));
                }
                lastObstacleTime = now;
            }

            for (int i = obstacles.size() - 1; i >= 0; i--) {
                Obstacle o = obstacles.get(i);
                o.update();
                if (o.x + o.w < 0) obstacles.remove(i);
                else if (rectIntersect(pharaoh, o)) {
                    gameOver = true;
                }
            }

            for (int i = ankhs.size() - 1; i >= 0; i--) {
                Ankh a = ankhs.get(i);
                a.update();
                if (a.x + a.w < 0) ankhs.remove(i);
                else if (rectIntersect(pharaoh, a)) {
                    score += 10;
                    ankhs.remove(i);
                }
            }
        }

        private boolean rectIntersect(Pharaoh p, Obstacle o) {
            return p.x + 20 < o.x + o.w && p.x + p.w - 20 > o.x &&
                   p.y + 20 < o.y + o.h && p.y + p.h - 20 > o.y;
        }

        private boolean rectIntersect(Pharaoh p, Ankh a) {
            return p.x < a.x + a.w && p.x + p.w > a.x &&
                   p.y < a.y + a.h && p.y + p.h > a.y;
        }

        public void resetGame() {
            pharaoh = new Pharaoh(screenW / 4, screenH - 220, 100, 120);
            obstacles.clear();
            ankhs.clear();
            score = 0;
            gameOver = false;
            lastObstacleTime = System.currentTimeMillis();
        }

        public void draw(Canvas canvas) {
            if (canvas == null) return;

            // صحراء
            canvas.drawColor(Color.parseColor("#F4E4BC"));

            // سماء
            paint.setColor(Color.parseColor("#87CEEB"));
            canvas.drawRect(0, 0, screenW, screenH / 2, paint);

            // شمس
            paint.setColor(Color.YELLOW);
            canvas.drawCircle(screenW - 120, 120, 50, paint);

            // أرض
            paint.setColor(Color.parseColor("#CD853F"));
            canvas.drawRect(0, screenH - 180, screenW, screenH, paint);

            // أهرامات خلفية
            paint.setColor(Color.parseColor("#DEB887"));
            canvas.drawRect(0, screenH - 260, screenW / 3, screenH - 180, paint);
            canvas.drawRect(screenW / 3, screenH - 220, 2 * screenW / 3, screenH - 180, paint);
            canvas.drawRect(2 * screenW / 3, screenH - 280, screenW, screenH - 180, paint);

            // الفرعون
            paint.setColor(Color.parseColor("#8B4513"));
            canvas.drawRect(pharaoh.x, pharaoh.y, pharaoh.x + pharaoh.w, pharaoh.y + pharaoh.h, paint);
            paint.setColor(Color.BLACK);
            canvas.drawRect(pharaoh.x + 30, pharaoh.y + 30, pharaoh.x + 50, pharaoh.y + 50, paint);

            // العقبات (عقارب)
            paint.setColor(Color.parseColor("#2F4F4F"));
            for (Obstacle o : obstacles) {
                canvas.drawRect(o.x, o.y, o.x + o.w, o.y + o.h, paint);
                paint.setColor(Color.BLACK);
                canvas.drawRect(o.x + 15, o.y + 15, o.x + 25, o.y + 25, paint);
                paint.setColor(Color.parseColor("#2F4F4F"));
            }

            // عنخ (نقاط)
            paint.setColor(Color.GOLD);
            for (Ankh a : ankhs) {
                canvas.drawRect(a.x, a.y, a.x + a.w, a.y + a.h, paint);
            }

            // النقاط
            paint.setColor(Color.BLACK);
            paint.setTextSize(45);
            canvas.drawText("الفراعنة - النقاط: " + score, 20, 70, paint);

            if (gameOver) {
                paint.setColor(Color.RED);
                paint.setTextSize(65);
                canvas.drawText("انتهت اللعبة", screenW / 2 - 260, screenH / 2 - 40, paint);
                paint.setColor(Color.BLACK);
                paint.setTextSize(40);
                canvas.drawText("اضغط لإعادة البدء", screenW / 2 - 220, screenH / 2 + 50, paint);
            }
        }

        public void pause() {
            thread.setRunning(false);
        }

        public void resume() {
            thread.setRunning(true);
        }

        class GameThread extends Thread {
            private SurfaceHolder surfaceHolder;
            private GameView gameView;
            private boolean running = false;

            public GameThread(SurfaceHolder surfaceHolder, GameView gameView) {
                this.surfaceHolder = surfaceHolder;
                this.gameView = gameView;
            }

            public void setRunning(boolean running) {
                this.running = running;
            }

            @Override
            public void run() {
                Canvas canvas;
                while (running) {
                    canvas = null;
                    try {
                        canvas = surfaceHolder.lockCanvas(null);
                        synchronized (surfaceHolder) {
                            gameView.update();
                            gameView.draw(canvas);
                        }
                    } finally {
                        if (canvas != null) {
                            surfaceHolder.unlockCanvasAndPost(canvas);
                        }
                    }
                    try {
                        Thread.sleep(16);
                    } catch (InterruptedException e) {}
                }
            }
        }

        class Pharaoh {
            int x, y, w, h;
            double dy = 0;
            boolean onGround = true;

            Pharaoh(int x, int y, int w, int h) {
                this.x = x;
                this.y = y;
                this.w = w;
                this.h = h;
            }

            void jump() {
                if (onGround) {
                    dy = -22;
                    onGround = false;
                }
            }

            void update() {
                y += dy;
                dy += 1.4;
                if (y > screenH - 180 - h) {
                    y = screenH - 180 - h;
                    dy = 0;
                    onGround = true;
                }
            }
        }

        class Obstacle {
            int x, y, w, h;
            int speed = 13;

            Obstacle(int x, int y, int w, int h) {
                this.x = x;
                this.y = y;
                this.w = w;
                this.h = h;
            }

            void update() {
                x -= speed;
            }
        }

        class Ankh {
            int x, y, w, h;
            int speed = 13;

            Ankh(int x, int y, int w, int h) {
                this.x = x;
                this.y = y;
                this.w = w;
                this.h = h;
            }

            void update() {
                x -= speed;
            }
        }
    }
}
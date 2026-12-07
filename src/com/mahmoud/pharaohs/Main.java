package com.mahmoud.pharaohs;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class Main extends Activity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        gameView = new GameView(this);
        setContentView(gameView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
    }

    public static class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
        private final SurfaceHolder holder;
        private final Paint paint;
        private final Thread thread;
        private volatile boolean running = false;
        private int canvasWidth, canvasHeight;

        private float playerX, playerY, playerWidth, playerHeight;
        private float playerVelY = 0;
        private boolean onGround = false;
        private final float gravity = 1.2f;
        private final float jumpForce = -18f;

        private final java.util.ArrayList<Rect> obstacles = new java.util.ArrayList<>();
        private long lastObstacleTime;
        private final int obstacleWidth = 90;
        private final int obstacleHeight = 140;
        private float obstacleSpeed = 9f;

        private int score = 0;
        private boolean gameOver = false;

        public GameView(Context context) {
            super(context);
            holder = getHolder();
            holder.addCallback(this);
            paint = new Paint();
            paint.setAntiAlias(true);
            thread = new Thread(this);
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            canvasWidth = getWidth();
            canvasHeight = getHeight();
            if (canvasWidth == 0 || canvasHeight == 0) {
                canvasWidth = 720;
                canvasHeight = 1280;
            }
            resetGame();
            running = true;
            thread.start();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            canvasWidth = width;
            canvasHeight = height;
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            running = false;
            try { thread.join(1000); } catch (InterruptedException e) { e.printStackTrace(); }
        }

        public void resume() { running = true; }
        public void pause() { running = false; }

        private void resetGame() {
            playerWidth = canvasWidth * 0.12f;
            playerHeight = canvasHeight * 0.12f;
            playerX = canvasWidth * 0.15f;
            playerY = canvasHeight * 0.7f - playerHeight;
            playerVelY = 0;
            onGround = true;
            obstacles.clear();
            score = 0;
            gameOver = false;
            obstacleSpeed = 9f;
            lastObstacleTime = System.currentTimeMillis();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                if (gameOver) {
                    resetGame();
                } else {
                    if (onGround) {
                        playerVelY = jumpForce;
                        onGround = false;
                    }
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        public void run() {
            while (running) {
                if (!holder.getSurface().isValid()) continue;
                Canvas canvas = holder.lockCanvas();
                if (canvas != null) {
                    try {
                        update();
                        draw(canvas);
                    } finally {
                        holder.unlockCanvasAndPost(canvas);
                    }
                }
                try { Thread.sleep(16); } catch (InterruptedException e) { e.printStackTrace(); }
            }
        }

        private void update() {
            if (gameOver) return;

            long now = System.currentTimeMillis();
            if (now - lastObstacleTime > 1300) {
                Rect obs = new Rect(canvasWidth, (int)(canvasHeight * 0.7f - obstacleHeight),
                                   canvasWidth + obstacleWidth, (int)(canvasHeight * 0.7f));
                obstacles.add(obs);
                lastObstacleTime = now;
                obstacleSpeed += 0.15f;
            }

            playerVelY += gravity;
            playerY += playerVelY;
            float groundY = canvasHeight * 0.7f - playerHeight;
            if (playerY > groundY) {
                playerY = groundY;
                playerVelY = 0;
                onGround = true;
            }

            for (int i = obstacles.size() - 1; i >= 0; i--) {
                Rect obs = obstacles.get(i);
                obs.left -= (int)obstacleSpeed;
                obs.right -= (int)obstacleSpeed;

                Rect playerRect = new Rect((int)playerX, (int)playerY,
                                           (int)(playerX + playerWidth), (int)(playerY + playerHeight));
                if (Rect.intersects(playerRect, obs)) {
                    gameOver = true;
                }

                if (obs.right < 0) {
                    obstacles.remove(i);
                    score++;
                }
            }
        }

        @Override
        public void draw(Canvas canvas) {
            paint.setColor(Color.parseColor("#F5DEB3"));
            canvas.drawRect(0, 0, canvasWidth, canvasHeight, paint);

            paint.setColor(Color.parseColor("#87CEEB"));
            canvas.drawRect(0, 0, canvasWidth, canvasHeight * 0.7f, paint);

            paint.setColor(Color.parseColor("#D2B48C"));
            canvas.drawRect(0, canvasHeight * 0.7f, canvasWidth, canvasHeight, paint);

            paint.setColor(Color.parseColor("#CD853F"));
            for (int i = 0; i < canvasWidth; i += 220) {
                canvas.drawLine(i, canvasHeight * 0.7f, i + 110, canvasHeight * 0.35f, paint);
                canvas.drawLine(i + 110, canvasHeight * 0.35f, i + 220, canvasHeight * 0.7f, paint);
            }

            paint.setColor(Color.parseColor("#8B4513"));
            canvas.drawRect(playerX, playerY, playerX + playerWidth, playerY + playerHeight, paint);

            paint.setColor(Color.YELLOW);
            float crownY = playerY - playerHeight * 0.3f;
            canvas.drawLine(playerX, playerY, playerX + playerWidth * 0.3f, crownY, paint);
            canvas.drawLine(playerX + playerWidth * 0.3f, crownY, playerX + playerWidth * 0.5f, playerY, paint);
            canvas.drawLine(playerX + playerWidth * 0.5f, playerY, playerX + playerWidth * 0.7f, crownY, paint);
            canvas.drawLine(playerX + playerWidth * 0.7f, crownY, playerX + playerWidth, playerY, paint);

            paint.setColor(Color.parseColor("#A0522D"));
            for (Rect obs : obstacles) {
                canvas.drawRect(obs, paint);
                paint.setColor(Color.parseColor("#CD853F"));
                canvas.drawLine(obs.left, obs.bottom, obs.left + obs.width() / 2, obs.top, paint);
                canvas.drawLine(obs.left + obs.width() / 2, obs.top, obs.right, obs.bottom, paint);
                paint.setColor(Color.parseColor("#A0522D"));
            }

            paint.setColor(Color.BLACK);
            paint.setTextSize(60);
            canvas.drawText("Score: " + score, 40, 110, paint);

            if (gameOver) {
                paint.setColor(Color.RED);
                paint.setTextSize(110);
                canvas.drawText("GAME OVER", canvasWidth / 2 - 320, canvasHeight / 2, paint);
                paint.setTextSize(50);
                paint.setColor(Color.BLACK);
                canvas.drawText("Tap to restart", canvasWidth / 2 - 160, canvasHeight / 2 + 120, paint);
            }
        }
    }
}
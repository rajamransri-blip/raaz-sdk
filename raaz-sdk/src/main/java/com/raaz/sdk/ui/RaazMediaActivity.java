package com.raaz.sdk.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class RaazMediaActivity extends Activity {
    public static final String EXTRA_TYPE = "raaz_media_type";
    public static final String EXTRA_SOURCE = "raaz_media_source";
    public static final String EXTRA_TITLE = "raaz_media_title";

    @Override protected void onCreate(Bundle savedInstanceState) { super.onCreate(savedInstanceState); renderIntent(getIntent()); }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); renderIntent(intent); }

    private void renderIntent(Intent intent) {
        String type = intent.getStringExtra(EXTRA_TYPE);
        final String source = intent.getStringExtra(EXTRA_SOURCE);
        String title = intent.getStringExtra(EXTRA_TITLE);
        if (type == null) type = "video";
        if (title == null) title = "RAAZ Media";

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#090418"));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setBackgroundColor(Color.parseColor("#1B103D"));
        topBar.setPadding(24, 18, 24, 18);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(15);
        tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(tvTitle);

        Button closeBtn = new Button(this);
        closeBtn.setText("Close");
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setBackgroundColor(Color.parseColor("#7C3AED"));
        closeBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        topBar.addView(closeBtn);
        root.addView(topBar);

        FrameLayout stage = new FrameLayout(this);
        stage.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(stage);

        final ProgressBar loader = new ProgressBar(this);
        stage.addView(loader, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        if ("image".equalsIgnoreCase(type)) {
            final ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            stage.addView(iv, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            new Thread(new Runnable() {
                @Override public void run() {
                    final Bitmap bmp = loadBitmap(source);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            loader.setVisibility(View.GONE);
                            if (bmp != null) iv.setImageBitmap(bmp);
                            else Toast.makeText(RaazMediaActivity.this, "Cannot load image", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }).start();
        } else {
            final VideoView vv = new VideoView(this);
            stage.addView(vv, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));
            MediaController mc = new MediaController(this);
            mc.setAnchorView(vv);
            vv.setMediaController(mc);
            vv.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) { loader.setVisibility(View.GONE); vv.start(); }
            });
            vv.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer mp, int w, int e) {
                    loader.setVisibility(View.GONE);
                    Toast.makeText(RaazMediaActivity.this, "Cannot play video", Toast.LENGTH_LONG).show();
                    return true;
                }
            });
            if (source != null) {
                if (source.startsWith("http://") || source.startsWith("https://")) vv.setVideoURI(Uri.parse(source));
                else vv.setVideoPath(source);
            }
        }
        setContentView(root);
    }

    private Bitmap loadBitmap(String source) {
        if (source == null) return null;
        try {
            if (source.startsWith("http://") || source.startsWith("https://")) {
                HttpURLConnection c = (HttpURLConnection) new URL(source).openConnection();
                c.setConnectTimeout(10000);
                InputStream is = c.getInputStream();
                Bitmap b = BitmapFactory.decodeStream(is);
                is.close();
                c.disconnect();
                return b;
            }
            File f = new File(source);
            if (f.exists()) return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Exception ignored) {}
        return null;
    }
}

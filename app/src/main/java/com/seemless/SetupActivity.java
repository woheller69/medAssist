package com.seemless;

import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class SetupActivity extends AppCompatActivity {
    ActivityResultLauncher<Intent> install;
    ProgressBar progressBar;
    TextView extractedFileTV;
    Button startButton;
    CheckBox acceptLicense;
    ScrollView scrollView;
    LinearLayout downloadInstall;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_download);
        ThemeUtils.setStatusBarAppearance(this);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        progressBar = findViewById(R.id.progress_bar);
        extractedFileTV = findViewById(R.id.extracted_file);
        startButton = findViewById(R.id.button_start);
        downloadInstall = findViewById(R.id.download_install);
        acceptLicense = findViewById(R.id.accept_license);
        acceptLicense.setOnClickListener(view -> {
            if (acceptLicense.isChecked()) downloadInstall.setVisibility(View.VISIBLE);
        });

        scrollView = findViewById(R.id.scroll_view);
        // 1. Define listener
        ViewTreeObserver.OnScrollChangedListener scrollListener = () -> {
            View child = scrollView.getChildAt(0);
            if (child == null) return;
            int scrollY = scrollView.getScrollY();
            int viewHeight = scrollView.getHeight();
            int totalScrollHeight = child.getHeight();
            boolean contentFits = totalScrollHeight <= viewHeight;
            boolean scrolledToBottom = scrollY >= (totalScrollHeight - viewHeight - 5);
            acceptLicense.setEnabled(contentFits || scrolledToBottom);
        };

        // 2. Add listener
        scrollView.getViewTreeObserver().addOnScrollChangedListener(scrollListener);

        // 3. Trigger manual check to set initial state (after layout is complete)
        scrollView.post(scrollListener::onScrollChanged);

        File sdcardDataFolder = getExternalFilesDir(null);

        install = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri sourceUri = result.getData().getData();
                        if (!checkFileHeader(this, sourceUri)) Toast.makeText(this, "Select a GGUF file",Toast.LENGTH_LONG).show();
                        else copyUriToFile(this, sourceUri, sdcardDataFolder, "model.gguf");
                    };
                });

    }

    private void copyUriToFile(Context context, Uri sourceUri, File destDir, String fileName) {
        if (!destDir.exists()) {
            destDir.mkdirs();
        }

        progressBar.setVisibility(View.VISIBLE);
        progressBar.setIndeterminate(true);

        Executor executor = Executors.newSingleThreadExecutor();

        executor.execute(() -> {
            File destFile = new File(destDir, fileName);

            try (InputStream input = context.getContentResolver().openInputStream(sourceUri);
                 FileOutputStream output = new FileOutputStream(destFile)) {

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = input.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }
                output.flush();

            } catch (Exception e) {
                e.printStackTrace();
            }

            runOnUiThread(() -> {
                progressBar.setIndeterminate(false);
                progressBar.setVisibility(View.GONE);
                extractedFileTV.setVisibility(View.GONE);
                startButton.setVisibility(View.VISIBLE);
            });
        });
    }

    private boolean checkFileHeader(Context context, Uri sourceUri) {

        byte[] header = new byte[4];

        try (InputStream input = context.getContentResolver().openInputStream(sourceUri)) {
            int offset = 0;

            while (offset < header.length) {
                int count = input.read(header, offset, header.length - offset);
                if (count == -1) {
                    break;
                }
                offset += count;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return Arrays.toString(header).equals("[71, 71, 85, 70]"); //GGUF
    }

     public void downloadModel(View v){
         Toast.makeText(this,"Download",Toast.LENGTH_SHORT).show();
         startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF/blob/main/medgemma-1.5-4b-it-Q4_K_M.gguf")));
     }
    public void installModel(View v){
        if (acceptLicense.isChecked()){
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType ("*/*");
            install.launch(intent);
        } else {
            Toast.makeText(this, R.string.hint_accept_terms,Toast.LENGTH_SHORT).show();
        }
    }

    public void startMain(View v){
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    public void readLicense(View view) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://developers.google.com/health-ai-developer-foundations/terms")));
    }
}

package com.example.parkinghelper;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.audiofx.Equalizer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.text.DateFormat;
import java.util.Date;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private TextView tvStatus;
    private Button btnSave,btnNavigate,btnClear,btnCopy;
    private Prefs prefs;
    private FusedLocationProviderClient fused;
    private CancellationTokenSource cts;

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs=new Prefs(this);
        fused= LocationServices.getFusedLocationProviderClient(this);
        cts=new CancellationTokenSource();

        tvStatus=findViewById(R.id.tvStatus);
        btnSave=findViewById(R.id.btnSave);
        btnNavigate=findViewById(R.id.btnNavigate);
        btnClear=findViewById(R.id.btnClear);
        btnCopy=findViewById(R.id.btnCopy);

        permissionLauncher=registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),this::onPermissionResult);
        btnSave.setOnClickListener(v->requestLocationPermissionAndSave());
        btnNavigate.setOnClickListener(v->navigateToSavedSpot());
        btnClear.setOnClickListener(v->{
            prefs.clear();
            updateStatus();
            toast("Cleared saved spot");
        });
        btnCopy.setOnClickListener(v->copyCoords());
        updateStatus();
    }

    private void onPermissionResult(@NonNull Map<String,Boolean> result){
        boolean fine=Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
        boolean coarse=Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
        if(fine || coarse){
            saveParkingSpot();
        }
        else{
            toast("Location permission denied");
        }
    }

    private void requestLocationPermissionAndSave(){
        if(hasLocationPermission()){
            saveParkingSpot();
        }else{
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private boolean hasLocationPermission(){
        return ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)
                ==PackageManager.PERMISSION_GRANTED;
    }

    private void saveParkingSpot(){
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(location->{
                    if(location!=null){
                        prefs.saveSpot(location.getLatitude(),location.getLongitude(),System.currentTimeMillis());
                        updateStatus();
                        toast("Parking spot saved!!");
                    }else{
                        fused.getLastLocation()
                                .addOnSuccessListener(last->{
                                    if(last!=null){
                                        prefs.saveSpot(last.getLatitude(),last.getLongitude(),System.currentTimeMillis());
                                        updateStatus();
                                        toast("Parking spot saved(Last Known)!!");
                                    }
                                    else{
                                        showEnableLocationDialog();
                                    }
                                })
                                .addOnFailureListener(e->toast("Failed to get location: "+e.getMessage()));
                    }
                })
                .addOnFailureListener(e->toast("Failed to get location: "+e.getMessage()));
    }
    private void navigateToSavedSpot(){
        if(!prefs.hasSpot()){
            toast("No saved spot. Save first");
            return;
        }
        double lat=prefs.getLat();
        double lng=prefs.getLng();

        Uri gmmIntentUri=Uri.parse("geo:"+lat+","+lng+"?q="+lat+","+lng+"(My+Car)");
        Intent mapIntent=new Intent(Intent.ACTION_VIEW,gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if(mapIntent.resolveActivity(getPackageManager())!=null){
            startActivity(mapIntent);
        }else{
            startActivity(new Intent(Intent.ACTION_VIEW,gmmIntentUri));
        }
    }

    private void copyCoords(){
        if (!prefs.hasSpot()){
            toast("No saved spot to copy.");
            return;
        }
        String text=prefs.getLat()+","+ prefs.getLng();
        ClipboardManager cm=(ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("coords",text));
        toast("Copied: "+text);
    }

    private void updateStatus(){
        if(!prefs.hasSpot()){
            tvStatus.setText("No parking spot saved yet");
        }
        else{
            String time= DateFormat.getDateTimeInstance().format(new Date(prefs.getTIme()));
            String msg="Saved spot:\nLat: "+prefs.getLat()+"\nLng: "+prefs.getLng()+"\nAt: "+time;
            tvStatus.setText(msg);
        }
    }

    private void showEnableLocationDialog(){
        new AlertDialog.Builder(this)
                .setTitle("Enable Location")
                .setMessage("Turn on Gps/Location serivces and try again.")
                .setPositiveButton("Open Settings",(d,w)->{
                    Intent i=new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivity(i);
                })
                .setNegativeButton("Cancel",null).show();
    }

    private void toast(String s){
        Toast.makeText(this,s,Toast.LENGTH_SHORT).show();
    }

    @Override
    protected  void onDestroy(){
        super.onDestroy();
        if(cts!=null)cts.cancel();
    }
}
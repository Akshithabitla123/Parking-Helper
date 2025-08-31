package com.example.parkinghelper;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String FILE="Parking-prefs";
    private static final String KEY_HAS_SPOT="has_spot";
    private static final String KEY_LAT="lat";
    private static final String KEY_LNG="lng";
    private static final String KEY_TIME="time";

    private final SharedPreferences sp;
    public Prefs(Context ctx){
        sp=ctx.getSharedPreferences(FILE,Context.MODE_PRIVATE);
    }
    public void saveSpot(double lat, double lng, long timeMillis){
        sp.edit()
                .putBoolean(KEY_HAS_SPOT,true)
                .putLong(KEY_TIME,timeMillis)
                .putString(KEY_LAT,String.valueOf(lat))
                .putString(KEY_LNG,String.valueOf(lng))
                .apply();
    }
    public boolean hasSpot(){
        return sp.getBoolean(KEY_HAS_SPOT,false);
    }
    public double getLat(){
        try{
            return Double.parseDouble(sp.getString(KEY_LAT,"0"));
        }catch (Exception e){
            return 0;
        }
    }

    public double getLng(){
        try{
            return Double.parseDouble(sp.getString(KEY_LNG,"0"));
        }catch (Exception e){
            return 0;
        }
    }
    public long getTIme(){
        return sp.getLong(KEY_TIME,0);
    }
    public void clear(){
        sp.edit().clear().apply();
    }

}

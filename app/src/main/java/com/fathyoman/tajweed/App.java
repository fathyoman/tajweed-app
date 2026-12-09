package com.fathyoman.tajweed;

import android.app.Application;

public class App extends Application {
    private static App inst;
    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        Tj.init(this);
        Content.load(this);
    }
    public static App ctx() { return inst; }
}

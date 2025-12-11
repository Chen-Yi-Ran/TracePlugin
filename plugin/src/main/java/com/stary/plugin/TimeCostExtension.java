package com.stary.plugin;

import static java.util.Collections.emptySet;


import java.util.Set;

public class TimeCostExtension
{

    private long mThreshold = -1;
    private  String mPackage = "";
    private Set<String> includePackages = emptySet();
    private Set<String> excludePackages = emptySet();
    private boolean shouldLogMainThreadOnly = false;

    public TimeCostExtension(){}

    public long getThreshold() {
        return mThreshold;
    }

    public void setThreshold(long threshold) {
        mThreshold = threshold;
    }

    public String getAppPackage() {
        return mPackage;
    }

    public void setAppPackage(String p) {
        mPackage = p;
    }

    public void setIncludePackages(Set<String> a){
        includePackages = a;
    }

    public Set<String> getIncludePackages(){
        return includePackages;
    }

    public void setExcludePackages(Set<String> b){
        excludePackages = b;
    }

    public Set<String> getExcludePackages(){
        return excludePackages;
    }

    public boolean getShouldLogMainThreadOnly() {
        return shouldLogMainThreadOnly;
    }

    public void setShouldLogMainThreadOnly(boolean shouldLogMainThreadOnly) {
        this.shouldLogMainThreadOnly = shouldLogMainThreadOnly;
    }


}


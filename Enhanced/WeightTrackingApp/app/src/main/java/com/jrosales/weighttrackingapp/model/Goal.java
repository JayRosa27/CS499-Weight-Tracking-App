package com.jrosales.weighttrackingapp.model;

/*
*   Represents a user's target weight and its unit
 */
public class Goal {

    public final double weight;
    public final String unit;

    public Goal(double weight, String unit) {
        this.weight = weight;
        this.unit = unit;
    }
}

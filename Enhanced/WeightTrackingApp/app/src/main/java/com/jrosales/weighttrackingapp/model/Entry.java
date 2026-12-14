package com.jrosales.weighttrackingapp.model;

/*
 * Entry class
 * This is a simple model class.
 * It represents ONE weight entry from the database.
 *
 * Each time we read a row from the database,
 * we turn it into an Entry object.
 */

public class Entry {

    // These variables match the columns in the database table
    public int id;        // Unique ID for this entry (primary key)
    public String date;   // The date the weight was recorded
    public double weight; // The weight value
    public String unit;   // The unit (lbs or kg)

    /*
     * Constructor
     * This runs when we create a new Entry object.
     * It stores the values inside the object.
     */
    public Entry(int id, String date, double weight, String unit) {
        this.id = id;
        this.date = date;
        this.weight = weight;
        this.unit = unit;
    }
}
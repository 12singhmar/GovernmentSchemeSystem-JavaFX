package com.gsms.service;

import com.gsms.model.Application;

import java.util.Comparator;

// Sorts the officer's pending list: highest priority score first, and older applications first on a tie.
public class PriorityComparator implements Comparator<Application> {

    @Override
    public int compare(Application a, Application b) {
        if (a.getPriorityScore() != b.getPriorityScore()) {
            return Double.compare(b.getPriorityScore(), a.getPriorityScore());
        }
        return a.getApplyDate().compareTo(b.getApplyDate());
    }
}

package org.example.minsubooking.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.example.minsubooking.entity.Homestay;

@Data
@AllArgsConstructor
public class RecommendationItem {
    private Homestay homestay;
    private String reason;
    private double score;
}

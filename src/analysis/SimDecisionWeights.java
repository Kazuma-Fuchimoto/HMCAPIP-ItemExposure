package analysis;


import org.apache.commons.math3.stat.StatUtils;
import util.FileOpen;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

import static org.apache.commons.math3.stat.StatUtils.normalize;

public class SimDecisionWeights {
    private Random RANDOM = new Random();
    String file_name;
    String folder_name;

    SimDecisionWeights(String file_name, String folder_name) {
        this.file_name = file_name;
        this.folder_name = folder_name;
    }

    private double logistic(double normalize) {
        double a = 1.0;
        double b = 1.0;
        double c = -1.0;

        return a / (b + Math.pow(Math.E, c * normalize));
    }

    public void NormalizePenalty(int sampleSize) {
        try {
            String dir_name = Paths.get("").toAbsolutePath() + "//item_exposure_penalty";
            Path fp = Paths.get(dir_name);
            try {
                Files.createDirectory(fp);
            } catch (IOException e) {
                System.out.println(e);
            }

            String fileName = fp + "/" + this.file_name;
            // 出力ファイルの作成
            FileWriter f = new FileWriter(fileName, false);
            PrintWriter p = new PrintWriter(new BufferedWriter(f));
            p.println("標準化露出数,乱数,proposal-Dec,proposal-Stoch,proposal-DecStoch");

            for (int i = 0; i < sampleSize; i++) {
                double normalize = RANDOM.nextGaussian();
                double rand = RANDOM.nextDouble();
                double logistic = this.logistic(normalize);
                double penalty = 0.0;
                if (RANDOM.nextDouble() < this.logistic(normalize)) {
                    penalty = 2;
                }

                p.print(normalize);
                p.print(",");
                p.print(rand);
                p.print(",");
                p.print(rand - logistic);
                p.print(",");
                p.print(rand - penalty);
                p.print(",");
                p.println(rand - logistic - penalty);
            }
            // ファイルに書き出し閉じる
            p.close();

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }


    public static void main(String[] args) {
        SimDecisionWeights sdw = new SimDecisionWeights("WeightsSimGus.csv", "");
        sdw.NormalizePenalty(50000);
    }
}

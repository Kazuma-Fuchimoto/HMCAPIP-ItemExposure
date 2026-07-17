package util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.DecimalFormat;
import java.util.Random;

import org.apache.commons.math3.distribution.LogNormalDistribution;

import lib.MTRandom;

public class SimulationItemGenerator {

    private static String PATH = ".//";
    public static String ITEMDBPATH = PATH + "ItemDB//20.csv";
    public static int num = 20;
    public static String[] field;
    public static DecimalFormat df = new DecimalFormat("0000");

    //シミュレーションによりパラメータを生成する関数
    //識別力母数は
    //log 2 a ~ N(0,1^2)
    //困難度母数は
    //      b ~ N(0,1^2)
    //で発生させる.

    //使用する乱数の初期化
    public Random rnd = null;
    public LogNormalDistribution dist = null;

    public SimulationItemGenerator(long seed) {
        double MU = 0; // ln(x)の平均μ 大きいほどグラフの右側が伸びる
        double SIGMA = 1.0; // ln(x)の標準偏差σ 大きいほどグラフが横に広がる
        rnd = new MTRandom(seed);
        dist = new LogNormalDistribution(MU, SIGMA);
    }

    public SimulationItemGenerator() {
        double MU = 1.0; // ln(x)の平均μ 大きいほどグラフの右側が伸びる
        double SIGMA = 1.0; // ln(x)の標準偏差σ 大きいほどグラフが横に広がる
        rnd = new MTRandom();
        dist = new LogNormalDistribution(MU, SIGMA);
    }

    //生成のための関数
    public Item GenerateItem() {

        double a = rnd.nextGaussian();
        a = Math.pow(Math.E, a);
//        double a = dist.sample();
        double b = rnd.nextGaussian();
        return new Item(a, b);
    }

    public void generate() {
        File file = new File(ITEMDBPATH);
        try {
            PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(file)));

//            for (int i = 0; i < field.length; i++) {
//                for (int j = 0; j < num / field.length; j++) {
            for (int j = 0; j < num; j++) {
                    String data = "";

                    Item tmp = this.GenerateItem();
                    tmp.id = "A" + "_" + this.df.format(j + 1);
                    tmp.field = "A";

                    data += tmp.id;
                    data += ",";
                    data += tmp.field;
                    data += ",";
                    data += tmp.a;
                    data += ",";
                    data += tmp.b;

                    pw.println(data);
                }
//            }
            pw.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SimulationItemGenerator gene = new SimulationItemGenerator();
        gene.generate();
    }
}

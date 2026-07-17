package util;

import java.io.File;
import java.util.ArrayList;

public class Conditioner {
    private ArrayList<Item> ItemBank;
    private int NoGroupItem;

    public Conditioner(ArrayList<Item> _ItemBank, int _NoGroupItem) {
        ItemBank = _ItemBank;
        NoGroupItem = _NoGroupItem;
    }

    public double[][][] execute() {
        //double[][][] conInfo = new double[3][5][2];
        double[] theta = {-2, -1, 0, 1, 2};
        double[] sumInfo = new double[theta.length];
        double[] aveInfo = new double[theta.length];
        double[] diffInfo = new double[theta.length];
        double[] sdInfo = new double[theta.length];

        for (int i = 0; i < ItemBank.size(); i++) {
            for (int t = 0; t < sumInfo.length; t++) {
                sumInfo[t] += ItemBank.get(i).getInfo(theta[t]);
            }
        }

        for (int i = 0; i < sumInfo.length; i++) {
            aveInfo[i] = sumInfo[i] / ItemBank.size();
        }

        for (int i = 0; i < ItemBank.size(); i++) {
            for (int t = 0; t < sumInfo.length; t++) {
                double diff = ItemBank.get(i).getInfo(theta[t]) - aveInfo[t];
                diffInfo[t] += diff * diff;
            }
        }

        for (int i = 0; i < sumInfo.length; i++) {
            sdInfo[i] = Math.sqrt(diffInfo[i] / ItemBank.size());
        }

        double[][][] conInfo = {
                {{-2, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.1, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.1}, {-1, aveInfo[1] * NoGroupItem + sdInfo[1] * NoGroupItem * 0.1, aveInfo[1] * NoGroupItem - sdInfo[1] * NoGroupItem * 0.1}, {0, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.1, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.1}, {1, aveInfo[3] * NoGroupItem + sdInfo[3] * NoGroupItem * 0.1, aveInfo[3] * NoGroupItem - sdInfo[3] * NoGroupItem * 0.1}, {2, aveInfo[4] * NoGroupItem + sdInfo[4] * NoGroupItem * 0.1, aveInfo[4] * NoGroupItem - sdInfo[4] * NoGroupItem * 0.1}},
                {{-2, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.25, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.25}, {-1, aveInfo[1] * NoGroupItem + sdInfo[1] * NoGroupItem * 0.25, aveInfo[1] * NoGroupItem - sdInfo[1] * NoGroupItem * 0.25}, {0, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.25, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.25}, {1, aveInfo[3] * NoGroupItem + sdInfo[3] * NoGroupItem * 0.25, aveInfo[3] * NoGroupItem - sdInfo[3] * NoGroupItem * 0.25}, {2, aveInfo[4] * NoGroupItem + sdInfo[4] * NoGroupItem * 0.25, aveInfo[4] * NoGroupItem - sdInfo[4] * NoGroupItem * 0.25}},
                {{-2, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.5, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.5}, {-1, aveInfo[1] * NoGroupItem + sdInfo[1] * NoGroupItem * 0.5, aveInfo[1] * NoGroupItem - sdInfo[1] * NoGroupItem * 0.5}, {0, aveInfo[2] * NoGroupItem + sdInfo[2] * NoGroupItem * 0.5, aveInfo[2] * NoGroupItem - sdInfo[2] * NoGroupItem * 0.5}, {1, aveInfo[3] * NoGroupItem + sdInfo[3] * NoGroupItem * 0.5, aveInfo[3] * NoGroupItem - sdInfo[3] * NoGroupItem * 0.5}, {2, aveInfo[4] * NoGroupItem + sdInfo[4] * NoGroupItem * 0.5, aveInfo[4] * NoGroupItem - sdInfo[4] * NoGroupItem * 0.5}},
        };


        return conInfo;
    }

    public static void main(String[] args) {
        String filename = ".//ItemDB/0500_0000.csv";
        File file = new File(filename);


        ArrayList<Item> itmdb = Reader.itemDBRead(filename);
        double[][][] conInfo = new Conditioner(itmdb, 30).execute();

        System.out.print(conInfo);

    }
}

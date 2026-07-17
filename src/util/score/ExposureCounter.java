package util.score;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Iterator;

import util.Item;

public class ExposureCounter implements ICalculationScore {

    public ArrayList<Item> ItemBank;

    @Override
    public void SetData(ArrayList<Item> ItemBank) {
        // TODO Auto-generated method stub
        this.ItemBank = ItemBank;
    }

    @Override
    public double Score(ArrayList<BitSet> Clique) {
        // TODO Auto-generated method stub
        if (Clique.size() == 0) {
            return 0;
        }

        BitSet tmp1;
        int l = Clique.get(0).size();
        int[] count = new int[l];
        for (int j = 0; j < l; j++) {
            count[j] = 0;
        }


        Iterator<BitSet> i = Clique.iterator();
        while (i.hasNext()) {
            tmp1 = i.next();
            for (int j = 0; j < l; j++) {
                if (tmp1.get(j)) {
                    count[j]++;
                }
            }
        }
        int max = -1;
        for (int j = 0; j < l; j++) {
            if (max < count[j]) {
                max = count[j];
            }
        }

        return max;
    }


}

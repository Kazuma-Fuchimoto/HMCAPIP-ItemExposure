package util.score;

import java.util.ArrayList;
import java.util.BitSet;

import util.Item;

public interface ICalculationScore {
    public void SetData(ArrayList<Item> ItemBank);
    public double Score(ArrayList<BitSet> Clique);
}

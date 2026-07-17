package basis;

import java.util.ArrayList;
import java.util.BitSet;

public interface IMultiThreadSolver {
    ArrayList<BitSet> Assemble(ArrayList<BitSet> clique, int parallelNumber);
    boolean AddSubGraph(ArrayList<BitSet> addTests, ArrayList<BitSet> subGraph);
}

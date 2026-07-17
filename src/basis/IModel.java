package basis;

import util.Constraint;

import java.util.ArrayList;
import java.util.BitSet;

public interface IModel {
    void setConstraint(Constraint con);
    void createModel(ArrayList<BitSet> clique);
    void solve(ArrayList<BitSet> clique);
    void exportCsv(int solveSize, int cliqueSize, int currentSize);
    void assemble(ArrayList<BitSet> clique);
}

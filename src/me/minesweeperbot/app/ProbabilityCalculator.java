package me.minesweeperbot.app;
import java.util.Map;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

public class ProbabilityCalculator {
	
	private final Map<List<Integer>, Integer> constraints;
	private final Integer[] edgeCells;
	private final Map<Integer, Integer> edgeCellsPosition;
	private final int unknownCellsCount;
	private final int unknownMinesCount;
	
	/**
	 * Contains the number of times a certain cell is a mine.
	 * 
	 * {@code this.mineCount.get(-1)} is the number of complete arrangements in which
	 * any one particular non-edge cell is a mine. All non-edge cells have
	 * the same probability.
	 */
	private Map<Integer, BigInteger> mineCount;
	private BigInteger totalPossibleArrangements;
	
	
	public ProbabilityCalculator(Matrix matrix, int unknownCellsCount, int unknownMinesCount) {
		this.constraints = matrix.getEquations();
		this.edgeCells = matrix.getKey().keySet().toArray(new Integer[0]);
		this.edgeCellsPosition = IntStream.range(0, this.edgeCells.length)
										  .boxed()
										  .collect(Collectors.toMap(
												  num -> this.edgeCells[num],
												  num -> num
										  ));
		this.unknownCellsCount = unknownCellsCount;
		this.unknownMinesCount = unknownMinesCount;
		
		this.mineCount = Arrays.stream(this.edgeCells)
							   .collect(Collectors.toMap(
									   cell -> cell,
									   count -> BigInteger.ZERO
							   ));
		this.mineCount.put(-1, BigInteger.ZERO);
		
		this.totalPossibleArrangements = BigInteger.ZERO;
	}
	
	/**
	 * @return {@link Map} where keys are each edge cell in row-major indexing,
	 *          non-edge cells are contained in the key {@code -1};
	 *          values are probability of cell being a mine,
	 *          or {@code null} if there are 0 possible arrangements.
	 *          If there are no non-edge cells, they will have a probability
	 *          of {@code 1.0}.
	 */
	public Map<Integer, BigDecimal> calc() {
		
		this.mineCount.replaceAll((cell, oldCount) -> BigInteger.ZERO);
		this.totalPossibleArrangements = BigInteger.ZERO;
		
		calculateAllArrangements(new HashSet<>(), 0);
		
		if (this.totalPossibleArrangements.equals(BigInteger.ZERO)) 
			return null;
		
		BigDecimal totalArrangements = new BigDecimal(this.totalPossibleArrangements);
		
		// If there are no non-edge cells, then make the probability 
		// of non-edge cells having a mine be 100%
		if (this.unknownCellsCount == this.edgeCells.length) {
			this.mineCount.put(-1, totalPossibleArrangements);
		}
		
		return this.mineCount.entrySet().stream()
										.collect(Collectors.toMap(
												Map.Entry::getKey, 
												entry -> new BigDecimal(entry.getValue())
														.divide(totalArrangements, 12, RoundingMode.HALF_UP)
												));
	}
	
	private void calculateAllArrangements(Set<Integer> mineAssignments, int decidedCount) {
		if (!isValidAssignment(mineAssignments, decidedCount)) 
			return;
		
		if (decidedCount == this.edgeCells.length) {
			addWeightsToMineCount(mineAssignments);
			return;
		}
		
		calculateAllArrangements(mineAssignments, decidedCount + 1);
		mineAssignments.add(this.edgeCells[decidedCount]);
		calculateAllArrangements(mineAssignments, decidedCount + 1);
		mineAssignments.remove(this.edgeCells[decidedCount]);
	}
	
	private boolean isValidAssignment(Set<Integer> mineAssignments, int decidedCount) {
		int assignedMinesCount = mineAssignments.size();
		int minesStillToPlace = this.unknownMinesCount - assignedMinesCount;
		int cellsStillUndecided = this.unknownCellsCount - decidedCount;
		
		// Check if the arrangement satisfies the total mine count
		if (minesStillToPlace < 0 || minesStillToPlace > cellsStillUndecided) 
			return false;
		
		for (var constraint : this.constraints.entrySet()) {
			List<Integer> cells = constraint.getKey();
			int requiredMines = constraint.getValue();
			
			int assignedMines = 0;
			int unassignedCells = 0;
			
			for (Integer cell : cells) {
				if (this.edgeCellsPosition.get(cell) < decidedCount) {
					if (mineAssignments.contains(cell)) {
						assignedMines++;
					} 
				} else {
					unassignedCells++;
				}
			}
			
			if (assignedMines > requiredMines) 
				return false;
			
			if (assignedMines + unassignedCells < requiredMines) 
				return false;
		}
		
		return true;
	}
	
	private void addWeightsToMineCount(Set<Integer> mineAssignments) {
		int assignedMinesCount = mineAssignments.size();
		int minesStillToPlace = this.unknownMinesCount - assignedMinesCount;
		int nonEdgeCellsCount = this.unknownCellsCount - this.edgeCells.length;
		
		BigInteger weight = combination(nonEdgeCellsCount, minesStillToPlace);
		
		this.totalPossibleArrangements = this.totalPossibleArrangements.add(weight);
		
		for (Integer cell : mineAssignments) {
			this.mineCount.put(cell, this.mineCount.get(cell).add(weight));
		}
		
		if (minesStillToPlace > 0) {
			BigInteger weightForNonEdgeCells = combination(nonEdgeCellsCount - 1, minesStillToPlace - 1);
			this.mineCount.put(-1, this.mineCount.get(-1).add(weightForNonEdgeCells));
		}
	}
	
	private BigInteger combination(int n, int r) {
		if (r < 0 || r > n) 
			return BigInteger.ZERO;
		
		// Symmetry property: nCr(n, r) == nCr(n, n-r)
		r = Math.min(r, n - r);
		
		BigInteger result = BigInteger.ONE;
		for (int i = 1; i <= r; i++) {
			result = result.multiply(BigInteger.valueOf((long) n - r + i))
		    			   .divide(BigInteger.valueOf(i));
		}
		
		return result;
	}
}
package com.dkostin.tictactoe.ai;

import com.dkostin.tictactoe.model.Board;
import com.dkostin.tictactoe.model.BoardRules;
import com.dkostin.tictactoe.model.CellPos;
import com.dkostin.tictactoe.model.Difficulty;
import com.dkostin.tictactoe.model.GameConfig;
import com.dkostin.tictactoe.model.Mark;
import com.dkostin.tictactoe.model.WinDirection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimax AI engine with Alpha-Beta pruning, iterative deepening,
 * Zobrist transposition tables, and configurable difficulty levels.
 *
 * <p>On classic 3x3 boards, {@link Difficulty#UNBEATABLE} performs a complete
 * exact search with zero heuristic cutoffs and is mathematically unbeatable.
 * On larger boards (4x4..7x7), it uses iterative deepening with a deterministic
 * node budget so search latency remains bounded and unit tests stay reproducible.
 */
public final class MinimaxAiEngine implements AiMoveSelector {

    private static final int WIN_SCORE = 1_000_000;
    private static final int INF = 10_000_000;
    private static final int MAX_SEARCH_NODES = 200_000;
    private static final int TT_SIZE = 1 << 16;
    private static final int TT_MASK = TT_SIZE - 1;

    private static final byte TT_EXACT = 0;
    private static final byte TT_LOWER = 1;
    private static final byte TT_UPPER = 2;

    private static final int MAX_CELLS = GameConfig.MAX_BOARD_SIZE * GameConfig.MAX_BOARD_SIZE;
    private static final long[][] ZOBRIST_KEYS = initZobristKeys();
    private static final long ZOBRIST_SIDE_TO_MOVE = 0x9E37_79B9_7F4A_7C15L;

    private static final Map<BoardRules, BoardGeometry> GEOMETRY_CACHE = new ConcurrentHashMap<>();

    private final Random random;

    public MinimaxAiEngine() {
        this(new Random());
    }

    public MinimaxAiEngine(Random random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public CellPos chooseMove(Board board, Mark aiMark, Difficulty difficulty) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(aiMark, "aiMark");
        Objects.requireNonNull(difficulty, "difficulty");
        if (!aiMark.isOccupied()) {
            throw new IllegalArgumentException("AI mark must be X or O");
        }
        if (board.isFull()) {
            throw new IllegalStateException("Cannot choose a move on a full board");
        }

        BoardGeometry geom = geometryFor(board.getRules());
        int[] cells = flattenBoard(board);
        int moveCount = board.getMoveCount();

        if (moveCount == 0 && difficulty == Difficulty.UNBEATABLE) {
            int center = geom.size / 2;
            return new CellPos(center, center);
        }

        return switch (difficulty) {
            case EASY -> chooseEasyMove(geom, cells, aiMark);
            case MEDIUM -> chooseMediumMove(geom, cells, aiMark);
            case HARD -> chooseHardMove(geom, cells, aiMark, moveCount);
            case UNBEATABLE -> chooseUnbeatableMove(geom, cells, aiMark, moveCount);
        };
    }

    private CellPos chooseEasyMove(BoardGeometry geom, int[] cells, Mark aiMark) {
        int aiCode = markToCode(aiMark);
        int oppCode = markToCode(aiMark.opposite());

        List<Integer> immediateWins = findImmediateWinningCells(geom, cells, aiCode);
        if (!immediateWins.isEmpty() && random.nextDouble() < 0.35) {
            return geom.toCellPos(immediateWins.get(random.nextInt(immediateWins.size())));
        }

        List<Integer> immediateBlocks = findImmediateWinningCells(geom, cells, oppCode);
        if (!immediateBlocks.isEmpty() && random.nextDouble() < 0.25) {
            return geom.toCellPos(immediateBlocks.get(random.nextInt(immediateBlocks.size())));
        }

        List<Integer> empty = collectAllEmpty(cells);
        return geom.toCellPos(empty.get(random.nextInt(empty.size())));
    }

    private CellPos chooseMediumMove(BoardGeometry geom, int[] cells, Mark aiMark) {
        int aiCode = markToCode(aiMark);
        int oppCode = markToCode(aiMark.opposite());

        List<Integer> immediateWins = findImmediateWinningCells(geom, cells, aiCode);
        if (!immediateWins.isEmpty()) {
            return geom.toCellPos(immediateWins.get(0));
        }

        List<Integer> immediateBlocks = findImmediateWinningCells(geom, cells, oppCode);
        if (!immediateBlocks.isEmpty() && random.nextDouble() < 0.80) {
            return geom.toCellPos(immediateBlocks.get(0));
        }

        SearchContext ctx = new SearchContext(geom, cells, aiCode, false, 0);
        int moveIdx = searchBestMoveAtFixedDepth(ctx, 2, true);
        return geom.toCellPos(moveIdx);
    }

    private CellPos chooseHardMove(BoardGeometry geom, int[] cells, Mark aiMark, int moveCount) {
        int aiCode = markToCode(aiMark);
        int oppCode = markToCode(aiMark.opposite());

        List<Integer> immediateWins = findImmediateWinningCells(geom, cells, aiCode);
        if (!immediateWins.isEmpty()) {
            return geom.toCellPos(immediateWins.get(0));
        }

        List<Integer> immediateBlocks = findImmediateWinningCells(geom, cells, oppCode);
        if (immediateBlocks.size() == 1) {
            return geom.toCellPos(immediateBlocks.get(0));
        }

        if (moveCount == 0) {
            if (geom.size == 3) {
                int[] openings = {4, 0, 2, 6, 8};
                return geom.toCellPos(openings[random.nextInt(openings.length)]);
            }
            int center = geom.size / 2;
            return new CellPos(center, center);
        }

        int emptyCount = geom.totalCells - moveCount;
        int depth = geom.size == 3 ? Math.min(5, emptyCount) : Math.min(4, emptyCount);
        boolean jitter = moveCount <= 2;

        SearchContext ctx = new SearchContext(geom, cells, aiCode, false, MAX_SEARCH_NODES);
        int moveIdx = searchBestMoveAtFixedDepth(ctx, depth, jitter);
        return geom.toCellPos(moveIdx);
    }

    private CellPos chooseUnbeatableMove(BoardGeometry geom, int[] cells, Mark aiMark, int moveCount) {
        int aiCode = markToCode(aiMark);
        int oppCode = markToCode(aiMark.opposite());

        List<Integer> immediateWins = findImmediateWinningCells(geom, cells, aiCode);
        if (!immediateWins.isEmpty()) {
            return geom.toCellPos(immediateWins.get(0));
        }

        List<Integer> immediateBlocks = findImmediateWinningCells(geom, cells, oppCode);
        if (immediateBlocks.size() == 1) {
            return geom.toCellPos(immediateBlocks.get(0));
        }

        int emptyCount = geom.totalCells - moveCount;

        if (geom.size == 3 && geom.winLength == 3) {
            SearchContext ctx = new SearchContext(geom, cells, aiCode, true, Integer.MAX_VALUE);
            int bestMove = searchExactRoot(ctx, emptyCount);
            return geom.toCellPos(bestMove);
        }

        int maxDepth = geom.size == 4 ? Math.min(10, emptyCount) : Math.min(7, emptyCount);
        SearchContext ctx = new SearchContext(geom, cells, aiCode, false, MAX_SEARCH_NODES);
        int bestMove = searchIterativeDeepening(ctx, maxDepth);
        return geom.toCellPos(bestMove);
    }

    private int searchExactRoot(SearchContext ctx, int maxDepth) {
        int[] candidates = generateCandidates(ctx, -1);
        int bestMove = candidates[0];
        int bestScore = -INF;
        int alpha = -INF;
        int beta = INF;

        for (int move : candidates) {
            ctx.makeMove(move, ctx.aiCode);
            int score;
            if (ctx.isWinAt(move, ctx.aiCode)) {
                score = WIN_SCORE - 1;
            } else if (ctx.emptyCount == 0) {
                score = 0;
            } else {
                score = -negamax(ctx, maxDepth - 1, 1, -beta, -alpha, ctx.oppCode);
            }
            ctx.unmakeMove(move, ctx.aiCode);

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (score > alpha) {
                alpha = score;
            }
        }
        return bestMove;
    }

    private int searchIterativeDeepening(SearchContext ctx, int maxDepth) {
        int[] candidates = generateCandidates(ctx, -1);
        int bestMove = candidates[0];

        for (int depth = 2; depth <= maxDepth; depth++) {
            int ttHint = ctx.probeBestMove();
            int[] ordered = generateCandidates(ctx, ttHint);
            int iterBestMove = ordered[0];
            int iterBestScore = -INF;
            int alpha = -INF;
            int beta = INF;
            boolean completed = true;

            for (int move : ordered) {
                if (ctx.aborted) {
                    completed = false;
                    break;
                }
                ctx.makeMove(move, ctx.aiCode);
                int score;
                if (ctx.isWinAt(move, ctx.aiCode)) {
                    score = WIN_SCORE - 1;
                } else if (ctx.emptyCount == 0) {
                    score = 0;
                } else {
                    score = -negamax(ctx, depth - 1, 1, -beta, -alpha, ctx.oppCode);
                }
                ctx.unmakeMove(move, ctx.aiCode);

                if (ctx.aborted) {
                    completed = false;
                    break;
                }
                if (score > iterBestScore) {
                    iterBestScore = score;
                    iterBestMove = move;
                }
                if (score > alpha) {
                    alpha = score;
                }
            }

            if (completed) {
                bestMove = iterBestMove;
                ctx.storeTT(depth, iterBestScore, TT_EXACT, bestMove);
                if (iterBestScore >= WIN_SCORE - 100) {
                    break;
                }
            } else {
                break;
            }
        }

        return bestMove;
    }

    private int searchBestMoveAtFixedDepth(SearchContext ctx, int depth, boolean jitter) {
        int[] candidates = generateCandidates(ctx, -1);
        int bestMove = candidates[0];
        int bestScore = -INF;
        int alpha = -INF;
        int beta = INF;

        for (int move : candidates) {
            ctx.makeMove(move, ctx.aiCode);
            int score;
            if (ctx.isWinAt(move, ctx.aiCode)) {
                score = WIN_SCORE - 1;
            } else if (ctx.emptyCount == 0) {
                score = 0;
            } else {
                score = -negamax(ctx, depth - 1, 1, -beta, -alpha, ctx.oppCode);
            }
            ctx.unmakeMove(move, ctx.aiCode);

            if (jitter && score > -WIN_SCORE / 2 && score < WIN_SCORE / 2) {
                score += random.nextInt(9) - 4;
            }
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (!jitter && score > alpha) {
                alpha = score;
            }
        }
        return bestMove;
    }

    private int negamax(
            SearchContext ctx,
            int depth,
            int ply,
            int alpha,
            int beta,
            int sideToMove) {
        ctx.nodesVisited++;
        if (ctx.nodesVisited >= ctx.maxNodes) {
            ctx.aborted = true;
            return 0;
        }

        int origAlpha = alpha;
        long hash = ctx.currentHash;
        int ttIdx = (int) (hash & TT_MASK);
        int ttHint = -1;

        if (ctx.ttHash[ttIdx] == hash) {
            ttHint = ctx.ttBestMove[ttIdx];
            if (ctx.ttDepth[ttIdx] >= depth) {
                int ttScore = ctx.ttScore[ttIdx];
                byte flag = ctx.ttFlag[ttIdx];
                if (flag == TT_EXACT) {
                    return ttScore;
                } else if (flag == TT_LOWER) {
                    if (ttScore > alpha) {
                        alpha = ttScore;
                    }
                } else if (flag == TT_UPPER) {
                    if (ttScore < beta) {
                        beta = ttScore;
                    }
                }
                if (alpha >= beta) {
                    return ttScore;
                }
            }
        }

        if (ctx.emptyCount == 0) {
            return 0;
        }
        if (depth <= 0) {
            return evaluateHeuristic(ctx, sideToMove);
        }

        int[] candidates = generateCandidates(ctx, ttHint);
        if (candidates.length == 0) {
            return 0;
        }

        int bestScore = -INF;
        int bestMove = candidates[0];
        int nextSide = 3 - sideToMove;

        for (int move : candidates) {
            ctx.makeMove(move, sideToMove);
            int score;
            if (ctx.isWinAt(move, sideToMove)) {
                score = WIN_SCORE - (ply + 1);
            } else if (ctx.emptyCount == 0) {
                score = 0;
            } else {
                score = -negamax(ctx, depth - 1, ply + 1, -beta, -alpha, nextSide);
            }
            ctx.unmakeMove(move, sideToMove);

            if (ctx.aborted) {
                return 0;
            }

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (score > alpha) {
                alpha = score;
            }
            if (alpha >= beta) {
                break;
            }
        }

        byte boundFlag;
        if (bestScore <= origAlpha) {
            boundFlag = TT_UPPER;
        } else if (bestScore >= beta) {
            boundFlag = TT_LOWER;
        } else {
            boundFlag = TT_EXACT;
        }
        ctx.storeTT(depth, bestScore, boundFlag, bestMove);
        return bestScore;
    }

    private int evaluateHeuristic(SearchContext ctx, int sideToMove) {
        BoardGeometry geom = ctx.geom;
        int[] cells = ctx.cells;
        int k = geom.winLength;
        int oppSide = 3 - sideToMove;

        int score = 0;
        for (int[] window : geom.windows) {
            int myCount = 0;
            int theirCount = 0;
            for (int cellIdx : window) {
                int v = cells[cellIdx];
                if (v == sideToMove) {
                    myCount++;
                } else if (v == oppSide) {
                    theirCount++;
                }
            }
            if (myCount > 0 && theirCount > 0) {
                continue;
            }
            if (myCount > 0) {
                score += windowWeight(k - myCount, true);
            } else if (theirCount > 0) {
                score -= windowWeight(k - theirCount, false);
            }
        }

        for (int i = 0; i < geom.totalCells; i++) {
            int v = cells[i];
            if (v == sideToMove) {
                score += geom.centerWeights[i];
            } else if (v == oppSide) {
                score -= geom.centerWeights[i];
            }
        }
        return score;
    }

    private static int windowWeight(int remaining, boolean forMover) {
        return switch (remaining) {
            case 0 -> WIN_SCORE;
            case 1 -> forMover ? 6_000 : 4_200;
            case 2 -> forMover ? 360 : 410;
            case 3 -> forMover ? 45 : 52;
            default -> 8;
        };
    }

    private int[] generateCandidates(SearchContext ctx, int ttHint) {
        BoardGeometry geom = ctx.geom;
        int[] cells = ctx.cells;

        boolean useLocalizedFilter = geom.size >= 5 && ctx.emptyCount > 12 && ctx.moveCount > 0;
        int[] buffer = new int[ctx.emptyCount];
        int[] scores = new int[ctx.emptyCount];
        int count = 0;

        for (int i = 0; i < geom.totalCells; i++) {
            if (cells[i] != 0) {
                continue;
            }
            if (useLocalizedFilter && !hasNeighborWithinTwo(geom, cells, i)) {
                continue;
            }
            buffer[count] = i;
            scores[count] = scoreCandidateOrdering(geom, cells, i, ttHint);
            count++;
        }

        if (count == 0) {
            for (int i = 0; i < geom.totalCells; i++) {
                if (cells[i] == 0) {
                    buffer[count] = i;
                    scores[count] = scoreCandidateOrdering(geom, cells, i, ttHint);
                    count++;
                }
            }
        }

        // Insertion sort descending by heuristic move-ordering score
        for (int i = 1; i < count; i++) {
            int move = buffer[i];
            int sc = scores[i];
            int j = i - 1;
            while (j >= 0 && scores[j] < sc) {
                buffer[j + 1] = buffer[j];
                scores[j + 1] = scores[j];
                j--;
            }
            buffer[j + 1] = move;
            scores[j + 1] = sc;
        }

        return Arrays.copyOf(buffer, count);
    }

    private static int scoreCandidateOrdering(
            BoardGeometry geom, int[] cells, int cellIdx, int ttHint) {
        if (cellIdx == ttHint) {
            return 1_000_000;
        }
        int score = geom.centerWeights[cellIdx];
        int k = geom.winLength;
        for (int winIdx : geom.cellToWindows[cellIdx]) {
            int[] window = geom.windows[winIdx];
            int c1 = 0;
            int c2 = 0;
            for (int idx : window) {
                if (cells[idx] == 1) {
                    c1++;
                } else if (cells[idx] == 2) {
                    c2++;
                }
            }
            if (c1 == 0 && c2 == 0) {
                score += 2;
            } else if (c1 > 0 && c2 == 0) {
                score += (c1 == k - 1) ? 10_000 : (c1 * c1 * 20);
            } else if (c2 > 0 && c1 == 0) {
                score += (c2 == k - 1) ? 10_000 : (c2 * c2 * 20);
            }
        }
        return score;
    }

    private static boolean hasNeighborWithinTwo(BoardGeometry geom, int[] cells, int cellIdx) {
        int n = geom.size;
        int r = cellIdx / n;
        int c = cellIdx % n;
        int rMin = Math.max(0, r - 2);
        int rMax = Math.min(n - 1, r + 2);
        int cMin = Math.max(0, c - 2);
        int cMax = Math.min(n - 1, c + 2);
        for (int rr = rMin; rr <= rMax; rr++) {
            int rowBase = rr * n;
            for (int cc = cMin; cc <= cMax; cc++) {
                if (cells[rowBase + cc] != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Integer> findImmediateWinningCells(
            BoardGeometry geom, int[] cells, int playerCode) {
        List<Integer> wins = new ArrayList<>();
        for (int i = 0; i < geom.totalCells; i++) {
            if (cells[i] != 0) {
                continue;
            }
            cells[i] = playerCode;
            boolean won = isWinAtCell(geom, cells, i, playerCode);
            cells[i] = 0;
            if (won) {
                wins.add(i);
            }
        }
        return wins;
    }

    private static boolean isWinAtCell(
            BoardGeometry geom, int[] cells, int cellIdx, int playerCode) {
        for (int winIdx : geom.cellToWindows[cellIdx]) {
            int[] window = geom.windows[winIdx];
            boolean full = true;
            for (int idx : window) {
                if (cells[idx] != playerCode) {
                    full = false;
                    break;
                }
            }
            if (full) {
                return true;
            }
        }
        return false;
    }

    private static List<Integer> collectAllEmpty(int[] cells) {
        List<Integer> empty = new ArrayList<>();
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == 0) {
                empty.add(i);
            }
        }
        return empty;
    }

    private static int[] flattenBoard(Board board) {
        int n = board.getSize();
        int[] cells = new int[n * n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                cells[r * n + c] = markToCode(board.getCell(r, c));
            }
        }
        return cells;
    }

    private static int markToCode(Mark mark) {
        return switch (mark) {
            case EMPTY -> 0;
            case X -> 1;
            case O -> 2;
        };
    }

    private static BoardGeometry geometryFor(BoardRules rules) {
        return GEOMETRY_CACHE.computeIfAbsent(rules, BoardGeometry::new);
    }

    private static long[][] initZobristKeys() {
        SplittableRandom rng = new SplittableRandom(0x5EED_71C7_AC70L);
        long[][] table = new long[MAX_CELLS][3];
        for (int i = 0; i < MAX_CELLS; i++) {
            table[i][1] = rng.nextLong();
            table[i][2] = rng.nextLong();
        }
        return table;
    }

    private static final class SearchContext {
        final BoardGeometry geom;
        final int[] cells;
        final int aiCode;
        final int oppCode;
        final int maxNodes;
        final long[] ttHash;
        final int[] ttDepth;
        final int[] ttScore;
        final byte[] ttFlag;
        final int[] ttBestMove;

        int moveCount;
        int emptyCount;
        long currentHash;
        int nodesVisited;
        boolean aborted;

        SearchContext(
                BoardGeometry geom,
                int[] initialCells,
                int aiCode,
                boolean exactMode,
                int maxNodes) {
            this.geom = geom;
            this.cells = initialCells.clone();
            this.aiCode = aiCode;
            this.oppCode = 3 - aiCode;
            this.maxNodes = exactMode ? Integer.MAX_VALUE : maxNodes;
            this.ttHash = new long[TT_SIZE];
            this.ttDepth = new int[TT_SIZE];
            this.ttScore = new int[TT_SIZE];
            this.ttFlag = new byte[TT_SIZE];
            this.ttBestMove = new int[TT_SIZE];
            Arrays.fill(this.ttBestMove, -1);

            int occupied = 0;
            long hash = ZOBRIST_SIDE_TO_MOVE;
            for (int i = 0; i < this.cells.length; i++) {
                int code = this.cells[i];
                if (code != 0) {
                    occupied++;
                    hash ^= ZOBRIST_KEYS[i][code];
                }
            }
            this.moveCount = occupied;
            this.emptyCount = geom.totalCells - occupied;
            this.currentHash = hash;
        }

        void makeMove(int cellIdx, int playerCode) {
            cells[cellIdx] = playerCode;
            moveCount++;
            emptyCount--;
            currentHash ^= ZOBRIST_KEYS[cellIdx][playerCode] ^ ZOBRIST_SIDE_TO_MOVE;
        }

        void unmakeMove(int cellIdx, int playerCode) {
            cells[cellIdx] = 0;
            moveCount--;
            emptyCount++;
            currentHash ^= ZOBRIST_KEYS[cellIdx][playerCode] ^ ZOBRIST_SIDE_TO_MOVE;
        }

        boolean isWinAt(int cellIdx, int playerCode) {
            return isWinAtCell(geom, cells, cellIdx, playerCode);
        }

        int probeBestMove() {
            int idx = (int) (currentHash & TT_MASK);
            return ttHash[idx] == currentHash ? ttBestMove[idx] : -1;
        }

        void storeTT(int depth, int score, byte flag, int bestMove) {
            int idx = (int) (currentHash & TT_MASK);
            if (ttHash[idx] != currentHash || depth >= ttDepth[idx]) {
                ttHash[idx] = currentHash;
                ttDepth[idx] = depth;
                ttScore[idx] = score;
                ttFlag[idx] = flag;
                ttBestMove[idx] = bestMove;
            }
        }
    }

    private static final class BoardGeometry {
        final int size;
        final int winLength;
        final int totalCells;
        final int[][] windows;
        final int[][] cellToWindows;
        final int[] centerWeights;

        BoardGeometry(BoardRules rules) {
            this.size = rules.size();
            this.winLength = rules.winLength();
            this.totalCells = rules.totalCells();

            List<int[]> winList = new ArrayList<>();
            List<List<Integer>> perCell = new ArrayList<>(totalCells);
            for (int i = 0; i < totalCells; i++) {
                perCell.add(new ArrayList<>());
            }

            for (WinDirection dir : WinDirection.values()) {
                int dr = dir.dRow();
                int dc = dir.dCol();
                for (int r = 0; r < size; r++) {
                    for (int c = 0; c < size; c++) {
                        int endR = r + (winLength - 1) * dr;
                        int endC = c + (winLength - 1) * dc;
                        if (endR < 0 || endR >= size || endC < 0 || endC >= size) {
                            continue;
                        }
                        int[] window = new int[winLength];
                        int winIdx = winList.size();
                        for (int step = 0; step < winLength; step++) {
                            int idx = (r + step * dr) * size + (c + step * dc);
                            window[step] = idx;
                            perCell.get(idx).add(winIdx);
                        }
                        winList.add(window);
                    }
                }
            }

            this.windows = winList.toArray(new int[0][]);
            this.cellToWindows = new int[totalCells][];
            this.centerWeights = new int[totalCells];
            double mid = (size - 1) / 2.0;

            for (int i = 0; i < totalCells; i++) {
                List<Integer> list = perCell.get(i);
                int[] arr = new int[list.size()];
                for (int j = 0; j < list.size(); j++) {
                    arr[j] = list.get(j);
                }
                this.cellToWindows[i] = arr;

                int r = i / size;
                int c = i % size;
                double dist = Math.abs(r - mid) + Math.abs(c - mid);
                this.centerWeights[i] = Math.max(1, (int) Math.round((size - dist) * 3.0));
            }
        }

        CellPos toCellPos(int cellIdx) {
            return new CellPos(cellIdx / size, cellIdx % size);
        }
    }
}

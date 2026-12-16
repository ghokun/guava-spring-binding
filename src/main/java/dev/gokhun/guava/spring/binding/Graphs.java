package dev.gokhun.guava.spring.binding;

import com.google.common.graph.Graph;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.ImmutableGraph;
import com.google.common.graph.ImmutableValueGraph;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.MutableValueGraph;
import com.google.common.graph.ValueGraph;
import com.google.common.graph.ValueGraphBuilder;
import java.util.List;
import java.util.Map;
import org.springframework.core.ResolvableType;

/**
 * Directed graphs that allow self-loops. A {@code Graph<N>} is bound as an adjacency map
 * {@code Map<N, List<N>>} (node to successors), a {@code ValueGraph<N, V>} as
 * {@code Map<N, Map<N, V>>} (node to successor to edge value).
 *
 * <p>{@code AbstractGraph} and {@code AbstractValueGraph} can be declared because every graph Guava
 * builds is an instance of them.
 */
final class Graphs implements GuavaFamily {

  private static boolean isValueGraph(Class<?> type) {
    return switch (type.getName()) {
      case GuavaNames.VALUE_GRAPH,
          GuavaNames.ABSTRACT_VALUE_GRAPH,
          GuavaNames.MUTABLE_VALUE_GRAPH,
          GuavaNames.IMMUTABLE_VALUE_GRAPH ->
          true;
      default -> false;
    };
  }

  @Override
  public ResolvableType shape(Class<?> type, ResolvableType declared) {
    if (isValueGraph(type)) {
      ResolvableType node = Shapes.generic(declared, ValueGraph.class, 0);
      return Shapes.map(node, Shapes.map(node, Shapes.generic(declared, ValueGraph.class, 1)));
    }
    ResolvableType node = Shapes.generic(declared, Graph.class, 0);
    return Shapes.map(node, Shapes.list(node));
  }

  @Override
  @SuppressWarnings("unchecked")
  public Object create(Class<?> type, Object source, ResolvableType declared) {
    boolean immutable =
        type.getName().equals(GuavaNames.IMMUTABLE_GRAPH)
            || type.getName().equals(GuavaNames.IMMUTABLE_VALUE_GRAPH);
    if (isValueGraph(type)) {
      MutableValueGraph<Object, Object> graph = ValueGraphBuilder.directed().allowsSelfLoops(true).build();
      ((Map<Object, Map<Object, Object>>) source)
          .forEach(
              (node, successors) -> {
                graph.addNode(node);
                successors.forEach((successor, value) -> graph.putEdgeValue(node, successor, value));
              });
      return immutable ? ImmutableValueGraph.copyOf(graph) : graph;
    }
    MutableGraph<Object> graph = GraphBuilder.directed().allowsSelfLoops(true).build();
    ((Map<Object, List<Object>>) source)
        .forEach(
            (node, successors) -> {
              graph.addNode(node);
              successors.forEach(successor -> graph.putEdge(node, successor));
            });
    return immutable ? ImmutableGraph.copyOf(graph) : graph;
  }
}

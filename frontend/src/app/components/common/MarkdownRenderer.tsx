import { memo } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import rehypeHighlight from 'rehype-highlight';
import { cn } from '../ui/utils';

interface MarkdownRendererProps {
  content: string;
  className?: string;
}

/**
 * Wrapper around react-markdown with GitHub-flavored markdown + syntax
 * highlighting. Links open safely in a new tab. Styling lives in the
 * `.markdown-body` class (see globals.css).
 */
function MarkdownRendererBase({ content, className }: MarkdownRendererProps) {
  return (
    <div className={cn('markdown-body', className)}>
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        rehypePlugins={[[rehypeHighlight, { detect: true, ignoreMissing: true }]]}
        components={{
          a: ({ node, ...props }) => <a {...props} target="_blank" rel="noopener noreferrer" />,
        }}
      >
        {content}
      </ReactMarkdown>
    </div>
  );
}

export const MarkdownRenderer = memo(MarkdownRendererBase);

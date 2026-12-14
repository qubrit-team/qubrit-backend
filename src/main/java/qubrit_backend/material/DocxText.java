package qubrit_backend.material;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** docx(zip) 안의 본문 XML에서 글자만 뽑는다. */
final class DocxText {

	// 압축을 풀었을 때 본문이 지나치게 큰 파일은 읽지 않는다
	private static final int MAX_BYTES = 5 * 1024 * 1024;

	private DocxText() {
	}

	/** 읽을 수 없으면 null */
	static String extract(byte[] docx) {
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(docx))) {
			for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
				if (entry.getName().equals("word/document.xml")) {
					String xml = new String(zip.readNBytes(MAX_BYTES), StandardCharsets.UTF_8);
					String text = xml.replace("</w:p>", "\n").replace("<w:tab/>", "\t")
							.replaceAll("<[^>]+>", "")
							.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
							.replace("&apos;", "'").replace("&amp;", "&").strip();
					return text.isEmpty() ? null : text;
				}
			}
		} catch (IOException e) {
			return null;
		}
		return null;
	}
}
